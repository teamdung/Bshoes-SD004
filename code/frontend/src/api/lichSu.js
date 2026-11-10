import { http } from './http'

export const lichSuApi = {
  findAll: () => http.get('/lich-su-hoa-don').then(r => r.data),
}
