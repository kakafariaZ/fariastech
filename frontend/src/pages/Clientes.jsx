import { useEffect, useState } from 'react';
import { Box, Button, TextField, Stack, Alert, Paper, Typography, Table, TableHead, TableRow, TableCell, TableBody, TableContainer, Dialog, DialogTitle, DialogContent, DialogActions, Pagination } from '@mui/material';
import { api, erro } from '../api';

const campos = [['nome', 'Nome completo'], ['telefone', 'Telefone'], ['whatsapp', 'WhatsApp'], ['cpf', 'CPF'], ['endereco', 'Endereço'], ['bairro', 'Bairro'], ['cidade', 'Cidade'], ['estado', 'UF'], ['cep', 'CEP'], ['observacoes', 'Observações']];
const zap = (n) => `https://wa.me/${n.length <= 11 ? '55' + n : n}`;

export default function Clientes() {
  const [busca, setBusca] = useState('');
  const [pagina, setPagina] = useState(0);
  const [dados, setDados] = useState();
  const [form, setForm] = useState(null);
  const [msg, setMsg] = useState('');
  const carregar = () => api.get('/clientes', { params: { busca, pagina } }).then((r) => setDados(r.data)).catch((e) => setMsg(erro(e)));
  useEffect(() => { carregar(); }, [busca, pagina]);

  async function salvar(e) {
    e.preventDefault();
    const d = Object.fromEntries(new FormData(e.target));
    d.estado = d.estado.toUpperCase() || null;
    try {
      await (form.id ? api.put(`/clientes/${form.id}`, d) : api.post('/clientes', d));
      setForm(null); setMsg(''); carregar();
    } catch (x) { setMsg(erro(x)); }
  }
  async function arquivar() {
    try { await api.delete(`/clientes/${form.id}`); setForm(null); carregar(); } catch (x) { setMsg(erro(x)); }
  }
  return (
    <Stack spacing={2}>
      <Stack direction="row" justifyContent="space-between">
        <Typography variant="h5">Clientes</Typography>
        <Button variant="contained" onClick={() => setForm({})}>Novo cliente</Button>
      </Stack>
      <TextField size="small" label="Buscar por nome ou telefone" value={busca} onChange={(e) => { setBusca(e.target.value); setPagina(0); }} />
      {msg && !form && <Alert severity="error">{msg}</Alert>}
      <TableContainer component={Paper}>
        <Table>
          <TableHead><TableRow><TableCell>Nome</TableCell><TableCell>Telefone</TableCell><TableCell>Cidade</TableCell><TableCell /></TableRow></TableHead>
          <TableBody>
            {dados?.content.map((c) => (
              <TableRow key={c.id}>
                <TableCell>{c.nome}</TableCell><TableCell>{c.telefone}</TableCell><TableCell>{c.cidade}</TableCell>
                <TableCell align="right">
                  <Button onClick={() => setForm(c)}>Editar</Button>
                  <Button href={zap(c.whatsapp || c.telefone)} target="_blank" rel="noreferrer">WhatsApp</Button>
                </TableCell>
              </TableRow>
            ))}
            {dados?.content.length === 0 && <TableRow><TableCell colSpan={4}>Nenhum cliente encontrado.</TableCell></TableRow>}
          </TableBody>
        </Table>
      </TableContainer>
      {dados?.totalPages > 1 && <Pagination count={dados.totalPages} page={pagina + 1} onChange={(_, p) => setPagina(p - 1)} />}
      <Dialog open={!!form} onClose={() => setForm(null)} fullWidth>
        <Box component="form" onSubmit={salvar}>
          <DialogTitle>{form?.id ? 'Editar cliente' : 'Novo cliente'}</DialogTitle>
          <DialogContent>
            <Stack spacing={2} sx={{ pt: 1 }}>
              {msg && <Alert severity="error">{msg}</Alert>}
              {campos.map(([n, r]) => <TextField key={n} name={n} label={r} defaultValue={form?.[n] || ''} required={n === 'nome' || n === 'telefone'} />)}
            </Stack>
          </DialogContent>
          <DialogActions>
            {form?.id && <Button color="inherit" onClick={arquivar}>Arquivar</Button>}
            <Button onClick={() => setForm(null)}>Cancelar</Button>
            <Button type="submit" variant="contained">Salvar cliente</Button>
          </DialogActions>
        </Box>
      </Dialog>
    </Stack>
  );
}
