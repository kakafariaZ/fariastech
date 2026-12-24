import axios from 'axios';
const baseURL = import.meta.env.VITE_API_URL || '/api';
export const api = axios.create({ baseURL, withCredentials: true });
api.interceptors.request.use(async (c) => {
  if (c.method !== 'get') {
    const { data } = await axios.get(`${baseURL}/auth/csrf`, { withCredentials: true });
    c.headers[data.headerName] = data.token;
  }
  return c;
});
export const erro = (e) => e.response?.data?.erro || 'Não foi possível concluir. Confira os dados e se o backend está rodando.';
export const brl = (v) => Number(v || 0).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
