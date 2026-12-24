import axios from 'axios';
export const api = axios.create({ baseURL: '/api' });
api.interceptors.request.use(async (c) => {
  if (c.method !== 'get') {
    const { data } = await axios.get('/api/auth/csrf');
    c.headers[data.headerName] = data.token;
  }
  return c;
});
export const erro = (e) => e.response?.data?.erro || 'Não foi possível concluir. Confira os dados e se o backend está rodando.';
export const brl = (v) => Number(v || 0).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
