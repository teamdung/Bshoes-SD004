import { http } from './http'

export const vaiTroApi = {
  findAll: () => http.get('/vai-tro').then(r => r.data),
  // Quyền của từng vai trò (chỉ xem): cố định ở backend HardcodedPermissions, UC-AD-17.
  quyen: () => http.get('/vai-tro/quyen').then(r => r.data),
}
