#!/usr/bin/env python3
"""
sql_to_drawio.py - Sinh so do ERD (draw.io) tu script DDL SQL Server.

Doc cac khoi CREATE TABLE / ALTER TABLE ... ADD trong script SQL Server
va xuat file .drawio (mxGraphModel XML khong nen) gom:
  * moi bang = 1 shape "table" (giong Entity Relation > Table cua draw.io),
    moi cot = 1 dong: [PK/FK/UQ] | ten cot | kieu du lieu
  * moi khoa ngoai = 1 canh ERD (edgeStyle=entityRelationEdgeStyle) noi
    dung dong cot FK cua bang con -> dong cot duoc tham chieu cua bang cha.

Chi dung thu vien chuan.  Cach dung:
    python sql_to_drawio.py [--sql PATH] [--out PATH]
"""

import argparse
import html
import os
import re
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict, OrderedDict

HERE = os.path.dirname(os.path.abspath(__file__))
DEFAULT_SQL = os.path.normpath(os.path.join(HERE, "..", "sqlBshoes.sql"))
DEFAULT_OUT = os.path.normpath(os.path.join(HERE, "..", "..", "doc", "erd_generated_from_sql.drawio"))

# ---------------------------------------------------------------------------
# Style (imitates doc/erd_thuc_the_chuc_nang.drawio: Arial, green #12A96B
# headers, grey #B5B5B5 borders, dark #4B4B4B connectors, red #F25B6A accent)
# ---------------------------------------------------------------------------
FONT = "Arial"
HEADER_FILL = "#12A96B"
HEADER_FONT = "#FFFFFF"
BORDER = "#B5B5B5"
TEXT = "#333333"
EDGE = "#4B4B4B"
FK_COLOR = "#F25B6A"
PK_ROW_FILL = "#E8F7F0"

HEADER_H = 30
ROW_H = 26
KEY_W = 46
FONT_SIZE = 11
GAP_X = 120
GAP_Y = 40
MAX_COL_HEIGHT = 1500   # wrap a dependency level into another column above this

# ---------------------------------------------------------------------------
# Lexical helpers
# ---------------------------------------------------------------------------
IDENT_PART = r'(?:\[[^\]]+\]|"[^"]+"|`[^`]+`|[\w#@$]+)'
IDENT = IDENT_PART + r'(?:\s*\.\s*' + IDENT_PART + r')*'


def strip_comments_and_strings(sql):
    """Remove -- and /* */ comments (nested /* */ supported) and blank out
    string literals to '' so that parentheses/keywords inside them do not
    confuse the parser."""
    out = []
    i, n = 0, len(sql)
    while i < n:
        c = sql[i]
        if c == "-" and sql.startswith("--", i):
            j = sql.find("\n", i)
            i = n if j < 0 else j
        elif c == "/" and sql.startswith("/*", i):
            depth, i = 1, i + 2
            while i < n and depth:
                if sql.startswith("/*", i):
                    depth, i = depth + 1, i + 2
                elif sql.startswith("*/", i):
                    depth, i = depth - 1, i + 2
                else:
                    i += 1
            out.append(" ")
        elif c == "'":
            # N'..' prefix already copied; skip literal with '' escapes
            i += 1
            while i < n:
                if sql[i] == "'":
                    if i + 1 < n and sql[i + 1] == "'":
                        i += 2
                        continue
                    break
                i += 1
            i += 1
            out.append("''")
        elif c == "[":
            j = sql.find("]", i)
            j = n - 1 if j < 0 else j
            out.append(sql[i:j + 1])
            i = j + 1
        else:
            out.append(c)
            i += 1
    return "".join(out)


def unquote_ident(name):
    """[dbo].[Table] -> Table (schema/db prefixes dropped)."""
    parts = re.findall(IDENT_PART, name)
    last = parts[-1] if parts else name
    if last[:1] in "[\"`" and len(last) > 1:
        last = last[1:-1]
    return last.strip()


def key(name):
    return unquote_ident(name).lower()


def match_paren(s, start):
    """s[start] == '(' -> index of matching ')' (or -1)."""
    depth = 0
    for i in range(start, len(s)):
        if s[i] == "(":
            depth += 1
        elif s[i] == ")":
            depth -= 1
            if depth == 0:
                return i
    return -1


def split_top_level(s, sep=","):
    parts, depth, cur = [], 0, []
    for ch in s:
        if ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
        if ch == sep and depth == 0:
            parts.append("".join(cur))
            cur = []
        else:
            cur.append(ch)
    if "".join(cur).strip():
        parts.append("".join(cur))
    return [p.strip() for p in parts if p.strip()]


def ident_list(s):
    """'(a, [b] ASC, c)' -> ['a','b','c']"""
    s = s.strip()
    if s.startswith("("):
        s = s[1:s.rfind(")")] if ")" in s else s[1:]
    out = []
    for p in split_top_level(s):
        m = re.match(IDENT, p)
        if m:
            out.append(unquote_ident(m.group(0)))
    return out


# ---------------------------------------------------------------------------
# Model
# ---------------------------------------------------------------------------
class Column:
    def __init__(self, name, ctype):
        self.name = name
        self.type = ctype
        self.pk = False
        self.fk = False
        self.unique = False
        self.not_null = False
        self.identity = False


class Table:
    def __init__(self, name):
        self.name = name
        self.columns = OrderedDict()   # lower name -> Column
        self.pk = []                   # list of column names
        self.uniques = []              # list of column-name lists

    def col(self, name):
        return self.columns.get(name.lower())


class ForeignKey:
    def __init__(self, table, cols, ref_table, ref_cols, name=None):
        self.table = table
        self.cols = cols
        self.ref_table = ref_table
        self.ref_cols = ref_cols
        self.name = name


TABLE_CONSTRAINT_RE = re.compile(
    r'^(?:CONSTRAINT\s+' + IDENT + r'\s+)?(PRIMARY\s+KEY|FOREIGN\s+KEY|UNIQUE|CHECK|INDEX|DEFAULT)\b',
    re.I)
REFS_RE = re.compile(r'\bREFERENCES\s+(' + IDENT + r')\s*(\([^)]*\))?', re.I)
TYPE_RE = re.compile(r'(' + IDENT + r')\s*(\(\s*(?:MAX|[\d\s,]+)\s*\))?', re.I)


class Schema:
    def __init__(self):
        self.tables = OrderedDict()    # lower name -> Table
        self.fks = []
        self.warnings = []

    # -- items inside CREATE TABLE (...) or ALTER TABLE ADD ... -------------
    def add_item(self, table, item):
        m = TABLE_CONSTRAINT_RE.match(item)
        if m:
            self.add_table_constraint(table, item, m)
        else:
            self.add_column(table, item)

    def add_table_constraint(self, table, item, m):
        kind = re.sub(r'\s+', ' ', m.group(1).upper())
        cname = None
        cm = re.match(r'CONSTRAINT\s+(' + IDENT + r')', item, re.I)
        if cm:
            cname = unquote_ident(cm.group(1))
        rest = item[m.end():]
        if kind == "PRIMARY KEY":
            pm = re.search(r'\(', rest)
            if pm:
                end = match_paren(rest, pm.start())
                cols = ident_list(rest[pm.start():end + 1])
                table.pk = cols
                for c in cols:
                    col = table.col(c)
                    if col:
                        col.pk = True
                        col.not_null = True
        elif kind == "UNIQUE":
            pm = re.search(r'\(', rest)
            if pm:
                end = match_paren(rest, pm.start())
                cols = ident_list(rest[pm.start():end + 1])
                table.uniques.append(cols)
                if len(cols) == 1 and table.col(cols[0]):
                    table.col(cols[0]).unique = True
        elif kind == "FOREIGN KEY":
            pm = re.search(r'\(', rest)
            rm = REFS_RE.search(rest)
            if pm and rm:
                end = match_paren(rest, pm.start())
                cols = ident_list(rest[pm.start():end + 1])
                ref_cols = ident_list(rm.group(2)) if rm.group(2) else []
                self.add_fk(table, cols, unquote_ident(rm.group(1)), ref_cols, cname)
            else:
                self.warnings.append("Khong doc duoc FOREIGN KEY: %s" % item[:80])
        # CHECK / INDEX / DEFAULT constraints are ignored on purpose.

    def add_column(self, table, item):
        nm = re.match(r'(' + IDENT_PART + r')\s*', item)
        if not nm:
            self.warnings.append("Khong doc duoc cot: %s" % item[:80])
            return
        name = unquote_ident(nm.group(1))
        rest = item[nm.end():]
        if re.match(r'AS\b', rest, re.I):            # computed column
            ctype = "computed"
            tail = ""
        else:
            tm = TYPE_RE.match(rest)
            if not tm:
                self.warnings.append("Khong doc duoc kieu cot %s.%s" % (table.name, name))
                return
            base = unquote_ident(tm.group(1)).upper()
            args = re.sub(r'\s+', '', tm.group(2) or "").upper()
            ctype = base + args
            tail = rest[tm.end():]
        col = Column(name, ctype)
        # flatten parenthesised expressions (DEFAULT (getdate()), CHECK (...))
        flat = re.sub(r'\s+', ' ', tail)
        if re.search(r'\bIDENTITY\b', flat, re.I):
            col.identity = True
        if re.search(r'\bNOT\s+NULL\b', flat, re.I):
            col.not_null = True
        if re.search(r'\bPRIMARY\s+KEY\b', flat, re.I):
            col.pk = True
            col.not_null = True
            table.pk = [name]
        if re.search(r'\bUNIQUE\b', flat, re.I):
            col.unique = True
        table.columns[name.lower()] = col
        for rm in REFS_RE.finditer(flat):
            ref_cols = ident_list(rm.group(2)) if rm.group(2) else []
            cm = re.search(r'\bCONSTRAINT\s+(' + IDENT + r')\s+(?:FOREIGN\s+KEY\s+)?REFERENCES', flat, re.I)
            self.add_fk(table, [name], unquote_ident(rm.group(1)), ref_cols,
                        unquote_ident(cm.group(1)) if cm else None)

    def add_fk(self, table, cols, ref_table, ref_cols, name):
        self.fks.append(ForeignKey(table.name, cols, ref_table, ref_cols, name))

    # -- finalize -----------------------------------------------------------
    def resolve(self):
        resolved = []
        for fk in self.fks:
            t = self.tables.get(fk.table.lower())
            rt = self.tables.get(fk.ref_table.lower())
            if t is None or rt is None:
                self.warnings.append("FK %s(%s) -> %s: bang tham chieu khong co trong script, bo qua"
                                     % (fk.table, ",".join(fk.cols), fk.ref_table))
                continue
            fk.table, fk.ref_table = t.name, rt.name
            if not fk.ref_cols:
                fk.ref_cols = list(rt.pk)
            for c in fk.cols:
                col = t.col(c)
                if col:
                    col.fk = True
                else:
                    self.warnings.append("FK tren cot khong ton tai %s.%s" % (t.name, c))
            resolved.append(fk)
        self.fks = resolved
        for t in self.tables.values():
            for c in t.pk:
                col = t.col(c)
                if col:
                    col.pk = True


def parse_sql(text):
    sql = strip_comments_and_strings(text)
    schema = Schema()
    stmt_re = re.compile(r'\b(CREATE\s+TABLE|ALTER\s+TABLE)\s+(' + IDENT + r')', re.I)
    stop_re = re.compile(
        r';|^\s*GO\s*$|\b(?:CREATE|ALTER|INSERT|UPDATE|DELETE|DROP|EXEC|EXECUTE|SELECT|'
        r'DECLARE|SET|IF|BEGIN|END|PRINT|USE|TRUNCATE|MERGE)\b',
        re.I | re.M)
    pos = 0
    while True:
        m = stmt_re.search(sql, pos)
        if not m:
            break
        verb = re.sub(r'\s+', ' ', m.group(1).upper())
        raw_name = m.group(2)
        name = unquote_ident(raw_name)
        pos = m.end()
        if name.startswith("#") or name.startswith("@"):
            continue  # temp table / table variable
        if verb == "CREATE TABLE":
            p = sql.find("(", m.end())
            # the '(' must follow the name directly (allow whitespace)
            if p < 0 or sql[m.end():p].strip():
                continue
            end = match_paren(sql, p)
            if end < 0:
                schema.warnings.append("CREATE TABLE %s: thieu dau ')'" % name)
                continue
            table = Table(name)
            schema.tables[name.lower()] = table   # re-create overrides
            body = sql[p + 1:end]
            items = split_top_level(body)
            # columns first so table-level constraints can see them
            cons = [it for it in items if TABLE_CONSTRAINT_RE.match(it)]
            for it in items:
                if not TABLE_CONSTRAINT_RE.match(it):
                    schema.add_column(table, it)
            for it in cons:
                schema.add_item(table, it)
            pos = end + 1
        else:  # ALTER TABLE
            # find statement end: ';' / GO / next statement keyword at depth 0
            start = m.end()
            i, depth, end = start, 0, len(sql)
            while i < len(sql):
                ch = sql[i]
                if ch == "(":
                    depth += 1
                elif ch == ")":
                    depth -= 1
                elif depth == 0:
                    sm = stop_re.match(sql, i)
                    if sm and (i == start or not re.match(r'[\w$#@]', sql[i - 1])):
                        word = sm.group(0).strip().upper()
                        prev = sql[max(start, i - 12):i]
                        is_action = (word in ("DELETE", "UPDATE") and re.search(r'\bON\s*$', prev, re.I)) or (
                            word == "SET" and re.match(r'SET\s+(NULL|DEFAULT)', sql[i:], re.I))
                        if not is_action:   # ON DELETE/UPDATE, SET NULL/DEFAULT are FK actions
                            end = i
                            break
                i += 1
            stmt = sql[start:end]
            pos = end
            table = schema.tables.get(name.lower())
            am = re.match(r'\s*(?:WITH\s+(?:NO)?CHECK\s+)?ADD\b', stmt, re.I)
            if not am:
                continue   # DROP / ALTER COLUMN / CHECK CONSTRAINT ... ignored
            if table is None:
                schema.warnings.append("ALTER TABLE %s: bang chua duoc CREATE, bo qua" % name)
                continue
            for it in split_top_level(stmt[am.end():]):
                it = re.sub(r'^\s*ADD\s+', '', it, flags=re.I)
                schema.add_item(table, it)
    schema.resolve()
    return schema


# ---------------------------------------------------------------------------
# Layout
# ---------------------------------------------------------------------------
def text_w(s, px=6.6):
    return int(len(s) * px) + 16


def table_size(t):
    name_w = max([text_w(c.name) for c in t.columns.values()] + [80])
    type_w = max([text_w(c.type) for c in t.columns.values()] + [60])
    w = max(KEY_W + name_w + type_w, text_w(t.name, 8.0) + 20, 200)
    h = HEADER_H + ROW_H * max(1, len(t.columns))
    return w, h, name_w, type_w


def layout(schema):
    tables = list(schema.tables.values())
    parents = defaultdict(set)   # child -> parents
    adj = defaultdict(set)
    for fk in schema.fks:
        if fk.table != fk.ref_table:
            parents[fk.table].add(fk.ref_table)
            adj[fk.table].add(fk.ref_table)
            adj[fk.ref_table].add(fk.table)

    # connected components (in script order)
    seen, comps = set(), []
    for t in tables:
        if t.name in seen:
            continue
        stack, comp = [t.name], []
        seen.add(t.name)
        while stack:
            x = stack.pop()
            comp.append(x)
            for y in adj[x]:
                if y not in seen:
                    seen.add(y)
                    stack.append(y)
        comps.append(comp)
    order = {t.name: i for i, t in enumerate(tables)}
    linked = sorted([c for c in comps if len(c) > 1], key=lambda c: -len(c))
    isolated = sorted([c[0] for c in comps if len(c) == 1], key=lambda n: order[n])

    # dependency level = longest path to a root parent (cycle-safe)
    level = {}

    def lvl(n, stack=()):
        if n in level:
            return level[n]
        if n in stack:
            return 0
        ps = parents.get(n, ())
        v = 0 if not ps else 1 + max(lvl(p, stack + (n,)) for p in ps)
        level[n] = v
        return v

    sizes = {t.name: table_size(t) for t in tables}
    pos = {}
    x0 = 40
    y_top = 40
    for comp in linked:
        for n in comp:
            lvl(n)
        by_level = defaultdict(list)
        for n in comp:
            by_level[level[n]].append(n)
        rank = {}
        x = x0
        for L in sorted(by_level):
            names = by_level[L]
            # barycentre ordering w.r.t. already-placed neighbours
            def bary(n):
                ys = [rank[p] for p in adj[n] if p in rank]
                return (sum(ys) / len(ys) if ys else 1e9, order[n])
            names.sort(key=bary)
            # split into sub-columns so no column gets too tall
            cols, cur, cur_h = [], [], 0
            for n in names:
                h = sizes[n][1]
                if cur and cur_h + h > MAX_COL_HEIGHT:
                    cols.append(cur)
                    cur, cur_h = [], 0
                cur.append(n)
                cur_h += h + GAP_Y
            if cur:
                cols.append(cur)
            for colnames in cols:
                y = y_top
                colw = max(sizes[n][0] for n in colnames)
                for n in colnames:
                    pos[n] = (x, y)
                    rank[n] = y + sizes[n][1] / 2.0
                    y += sizes[n][1] + GAP_Y
                x += colw + GAP_X
        x0 = x
    # isolated tables: grid to the right
    if isolated:
        x, y, colw = x0, y_top, 0
        for n in isolated:
            w, h = sizes[n][0], sizes[n][1]
            if y > y_top and y + h > y_top + MAX_COL_HEIGHT:
                x += colw + GAP_X
                y, colw = y_top, 0
            pos[n] = (x, y)
            y += h + GAP_Y
            colw = max(colw, w)
    return pos, sizes


# ---------------------------------------------------------------------------
# draw.io XML
# ---------------------------------------------------------------------------
def esc(s):
    return html.escape(str(s), quote=True)


def build_drawio(schema, title="ERD"):
    pos, sizes = layout(schema)
    cells = ['<mxCell id="0"/>', '<mxCell id="1" parent="0"/>']
    row_id = {}   # (table lower, column lower) -> row cell id
    ids = {"n": 1}

    def nid(prefix):
        ids["n"] += 1
        return "%s-%d" % (prefix, ids["n"])

    table_style = (
        "shape=table;startSize=%d;container=1;collapsible=1;childLayout=tableLayout;"
        "fixedRows=1;rowLines=0;fontStyle=1;align=center;resizeLast=1;html=1;whiteSpace=wrap;"
        "fillColor=%s;swimlaneFillColor=#FFFFFF;strokeColor=%s;fontColor=%s;fontFamily=%s;"
        "fontSize=13;arcSize=5;rounded=1;" % (HEADER_H, HEADER_FILL, HEADER_FILL, HEADER_FONT, FONT))
    row_style = (
        "shape=tableRow;horizontal=0;startSize=0;swimlaneHead=0;swimlaneBody=0;fillColor=%s;"
        "collapsible=0;dropTarget=0;points=[[0,0.5],[1,0.5]];portConstraint=eastwest;"
        "top=0;left=0;right=0;bottom=%d;strokeColor=%s;html=1;")
    cell_style = (
        "shape=partialRectangle;connectable=0;fillColor=none;top=0;left=0;bottom=0;right=0;"
        "overflow=hidden;whiteSpace=wrap;html=1;fontFamily=%s;fontSize=%d;fontColor=%s;"
        "align=%s;spacingLeft=%d;fontStyle=%d;")

    for t in schema.tables.values():
        x, y = pos[t.name]
        w, h, name_w, type_w = sizes[t.name]
        type_w = w - KEY_W - name_w
        tid = nid("tbl")
        cells.append('<mxCell id="%s" value="%s" style="%s" vertex="1" parent="1">'
                     '<mxGeometry x="%d" y="%d" width="%d" height="%d" as="geometry"/></mxCell>'
                     % (tid, esc(t.name), esc(table_style), x, y, w, h))
        cols = list(t.columns.values())
        last_pk_idx = max([i for i, c in enumerate(cols) if c.pk] or [-1])
        for i, c in enumerate(cols):
            rid = nid("row")
            row_id[(t.name.lower(), c.name.lower())] = rid
            fill = PK_ROW_FILL if c.pk else "none"
            sep = 1 if i == last_pk_idx and i < len(cols) - 1 else 0
            cells.append('<mxCell id="%s" value="" style="%s" vertex="1" parent="%s">'
                         '<mxGeometry y="%d" width="%d" height="%d" as="geometry"/></mxCell>'
                         % (rid, esc(row_style % (fill, sep, BORDER)), tid,
                            HEADER_H + i * ROW_H, w, ROW_H))
            marks = []
            if c.pk:
                marks.append("PK")
            if c.fk:
                marks.append("FK")
            if not marks and c.unique:
                marks.append("UQ")
            mark = ",".join(marks)
            key_color = FK_COLOR if c.fk else TEXT
            name_style = 5 if c.pk else (1 if c.fk else 0)   # bold+underline PK
            type_txt = c.type + (" NN" if c.not_null and not c.pk else "")
            parts = [
                (mark, KEY_W, key_color, "center", 0, 1),
                (c.name, name_w, key_color if c.fk and not c.pk else TEXT, "left", 6, name_style),
                (type_txt, type_w, "#666666", "left", 6, 2),
            ]
            cx = 0
            for val, cw, color, align, sp, fs in parts:
                cells.append('<mxCell id="%s" value="%s" style="%s" vertex="1" parent="%s">'
                             '<mxGeometry x="%d" width="%d" height="%d" as="geometry">'
                             '<mxRectangle width="%d" height="%d" as="alternateBounds"/>'
                             '</mxGeometry></mxCell>'
                             % (nid("c"), esc(val),
                                esc(cell_style % (FONT, FONT_SIZE, color, align, sp, fs)),
                                rid, cx, cw, ROW_H, cw, ROW_H))
                cx += cw

    drawn = 0
    for fk in schema.fks:
        child, parent = schema.tables[fk.table.lower()], schema.tables[fk.ref_table.lower()]
        src = row_id.get((child.name.lower(), fk.cols[0].lower()))
        ref_col = fk.ref_cols[0] if fk.ref_cols else None
        tgt = row_id.get((parent.name.lower(), ref_col.lower())) if ref_col else None
        if src is None or tgt is None:
            schema.warnings.append("Khong tim thay dong cot cho FK %s.%s -> %s.%s"
                                   % (child.name, fk.cols[0], parent.name, ref_col))
            continue
        ccols = [child.col(c) for c in fk.cols]
        not_null = all(c is not None and c.not_null for c in ccols)
        # child side: one-to-one when the FK columns are exactly the PK or a UNIQUE set
        fkset = [c.lower() for c in fk.cols]
        is_unique = (sorted(fkset) == sorted(p.lower() for p in child.pk)) or any(
            sorted(fkset) == sorted(u.lower() for u in uq) for uq in child.uniques) or (
            len(ccols) == 1 and ccols[0] is not None and ccols[0].unique)
        start = "ERzeroToOne" if is_unique else "ERmany"
        end = "ERmandOne" if not_null else "ERzeroToOne"
        style = ("edgeStyle=entityRelationEdgeStyle;fontSize=11;html=1;rounded=0;"
                 "strokeColor=%s;strokeWidth=1.2;fontFamily=%s;startArrow=%s;startFill=0;"
                 "endArrow=%s;endFill=0;startSize=10;endSize=10;" % (EDGE, FONT, start, end))
        cells.append('<mxCell id="%s" value="" style="%s" edge="1" parent="1" source="%s" target="%s">'
                     '<mxGeometry relative="1" as="geometry"/></mxCell>'
                     % (nid("fk"), esc(style), src, tgt))
        drawn += 1

    max_x = max([pos[n][0] + sizes[n][0] for n in pos] + [800]) + 40
    max_y = max([pos[n][1] + sizes[n][1] for n in pos] + [600]) + 40
    xml = (
        '<mxfile host="app.diagrams.net" agent="sql_to_drawio.py" version="24.7.17">\n'
        '<diagram id="erd-from-sql" name="%s">\n'
        '<mxGraphModel dx="%d" dy="%d" grid="1" gridSize="10" guides="1" tooltips="1" connect="1" '
        'arrows="1" fold="1" page="1" pageScale="1" pageWidth="%d" pageHeight="%d" math="0" shadow="0">\n'
        '<root>\n%s\n</root>\n</mxGraphModel>\n</diagram>\n</mxfile>\n'
        % (esc(title), max_x, max_y, max_x, max_y, "\n".join(cells)))
    return xml, drawn


# ---------------------------------------------------------------------------
def main(argv=None):
    ap = argparse.ArgumentParser(description="Sinh ERD draw.io tu script DDL SQL Server")
    ap.add_argument("--sql", default=DEFAULT_SQL, help="file SQL dau vao (mac dinh: %(default)s)")
    ap.add_argument("--out", default=DEFAULT_OUT, help="file .drawio dau ra (mac dinh: %(default)s)")
    ap.add_argument("--title", default="ERD (generated from SQL)", help="ten trang so do")
    args = ap.parse_args(argv)

    with open(args.sql, "r", encoding="utf-8-sig", errors="replace") as f:
        text = f.read()
    schema = parse_sql(text)
    if not schema.tables:
        print("Khong tim thay CREATE TABLE nao trong %s" % args.sql, file=sys.stderr)
        return 1
    xml, drawn = build_drawio(schema, args.title)
    ET.fromstring(xml)   # sanity check: well-formed XML
    out_dir = os.path.dirname(os.path.abspath(args.out))
    os.makedirs(out_dir, exist_ok=True)
    with open(args.out, "w", encoding="utf-8", newline="\n") as f:
        f.write(xml)

    for w in schema.warnings:
        print("WARN: " + w, file=sys.stderr)
    n_cols = sum(len(t.columns) for t in schema.tables.values())
    print("%d tables, %d columns, %d relationships (%d edges drawn) -> %s"
          % (len(schema.tables), n_cols, len(schema.fks), drawn, args.out))
    return 0


if __name__ == "__main__":
    sys.exit(main())
