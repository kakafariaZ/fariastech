import { useEffect, useState } from 'react';
import { Button, TextField, Stack, Alert, Paper, Typography, MenuItem, Autocomplete, Chip } from '@mui/material';
import { api, erro, brl } from '../api';

const servicos = { TROCA_LED: 'Troca de LED', PLACA: 'Conserto de placa', SOFTWARE: 'Atualização de software', OUTRO: 'Outro serviço' };
const num = (v) => (v === '' ? null : Number(v));

export default function Orcamentos() {
  const [lista, setLista] = useState([]);
  const [clientes, setClientes] = useState([]);
  const [cliente, setCliente] = useState(null);
  const [servico, setServico] = useState('TROCA_LED');
  const [pecas, setPecas] = useState([]);
  const [peca, setPeca] = useState({ nome: '', quantidade: 1, custoUnitario: '', precoCobradoUnitario: '', linkReferencia: '' });
  const [msg, setMsg] = useState(null);
  const falha = (e) => setMsg({ tipo: 'error', texto: erro(e) });
  const carregar = () => api.get('/orcamentos').then((r) => setLista(r.data.content)).catch(falha);
  const buscar = (busca) => api.get('/clientes', { params: { busca } }).then((r) => setClientes(r.data.content)).catch(falha);
  useEffect(() => { carregar(); buscar(''); }, []);

  function addPeca() {
    if (!peca.nome || peca.precoCobradoUnitario === '' || peca.custoUnitario === '') return;
    setPecas([...pecas, peca]);
    setPeca({ nome: '', quantidade: 1, custoUnitario: '', precoCobradoUnitario: '', linkReferencia: '' });
  }
  async function salvar(e) {
    e.preventDefault();
    if (!cliente) {
      setMsg({ tipo: 'error', texto: 'Selecione um cliente.' });
      return;
    }
    const form = e.target;
    const d = Object.fromEntries(new FormData(form));
    for (const k of ['polegadas', 'valorReferencia', 'maoDeObra', 'frete', 'acrescimos', 'desconto', 'garantiaDias']) d[k] = num(d[k] ?? '');
    try {
      const r = await api.post('/orcamentos', { ...d, clienteId: cliente.id, tipoServico: servico, pecas });
      setMsg({ tipo: 'success', texto: `${r.data.numero} salvo: ${brl(r.data.valorTotal)}` });
      form.reset(); setPecas([]); setCliente(null); carregar();
    } catch (x) { falha(x); }
  }
  async function decidir(id, acao) {
    try {
      const r = await api.post(`/orcamentos/${id}/${acao}`);
      setMsg({ tipo: 'success', texto: acao === 'aprovar' ? `Aprovado. OS ${r.data.numero} criada.` : 'Orçamento recusado.' });
      carregar();
    } catch (x) { falha(x); }
  }
  const campo = (name, label, extra) => <TextField name={name} label={label} fullWidth size="small" {...extra} />;
  const valor = { type: 'number', inputProps: { min: 0, step: '0.01' } };
  const linha = { direction: { xs: 'column', sm: 'row' }, spacing: 2 };
  const busca = [peca.nome, lista[0]?.modelo].filter(Boolean)[0] || '';

  return (
    <Stack spacing={2}>
      <Typography variant="h5">Orçamentos</Typography>
      {msg && <Alert severity={msg.tipo}>{msg.texto}</Alert>}
      <Paper component="form" onSubmit={salvar} sx={{ p: 2 }}>
        <Stack spacing={2}>
          <Autocomplete options={clientes} value={cliente} getOptionLabel={(c) => `${c.nome} (${c.telefone})`}
            isOptionEqualToValue={(a, b) => a.id === b.id} onChange={(_, v) => setCliente(v)}
            onInputChange={(_, v, motivo) => motivo === 'input' && buscar(v)}
            renderInput={(p) => <TextField {...p} label="Cliente" required size="small" />} />
          <Stack {...linha}>{campo('tipoAparelho', 'Aparelho', { required: true })}{campo('marca', 'Marca')}{campo('modelo', 'Modelo')}</Stack>
          <Stack {...linha}>{campo('polegadas', 'Polegadas', { type: 'number' })}{campo('numeroSerie', 'Número de série')}</Stack>
          {campo('defeitoRelatado', 'Defeito relatado', { required: true })}
          {campo('diagnostico', 'Diagnóstico técnico')}
          <TextField select size="small" label="Tipo de serviço" value={servico} onChange={(e) => setServico(e.target.value)}>
            {Object.entries(servicos).map(([k, v]) => <MenuItem key={k} value={k}>{v}</MenuItem>)}
          </TextField>
          {servico === 'PLACA' && <Stack {...linha}>{campo('valorReferencia', 'Valor de referência da TV', valor)}{campo('linkReferencia', 'Link da pesquisa')}</Stack>}
          {campo('maoDeObra', 'Mão de obra (vazio calcula LED e placa)', valor)}
          <Stack {...linha}>
            {[['nome', 'Peça'], ['quantidade', 'Qtd.'], ['custoUnitario', 'Custo'], ['precoCobradoUnitario', 'Preço cobrado'], ['linkReferencia', 'Link']].map(([k, r]) => (
              <TextField key={k} label={r} size="small" fullWidth type={k === 'nome' || k === 'linkReferencia' ? 'text' : 'number'}
                value={peca[k]} onChange={(e) => setPeca({ ...peca, [k]: e.target.value })} />
            ))}
          </Stack>
          <Stack direction="row" spacing={1} flexWrap="wrap" useFlexGap>
            <Button variant="outlined" onClick={addPeca}>Adicionar peça</Button>
            <Button disabled={!busca} target="_blank" rel="noreferrer" href={`https://lista.mercadolivre.com.br/${encodeURIComponent(busca)}`}>Buscar no Mercado Livre</Button>
            {pecas.map((p, i) => <Chip key={i} label={`${p.quantidade}× ${p.nome} (${brl(p.precoCobradoUnitario)})`} onDelete={() => setPecas(pecas.filter((_, j) => j !== i))} />)}
          </Stack>
          <Stack {...linha}>{campo('frete', 'Frete', valor)}{campo('acrescimos', 'Acréscimos', valor)}{campo('desconto', 'Desconto', valor)}{campo('garantiaDias', 'Garantia (dias)', { type: 'number', defaultValue: 90 })}</Stack>
          <Button type="submit" variant="contained">Salvar orçamento</Button>
        </Stack>
      </Paper>
      {lista.length === 0 && <Typography color="text.secondary">Nenhum orçamento ainda.</Typography>}
      {lista.map((o) => (
        <Paper key={o.id} sx={{ p: 2 }}>
          <Typography fontWeight={600}>{o.numero}: {o.tipoAparelho} {o.marca} {o.modelo}</Typography>
          <Typography color="text.secondary">{servicos[o.tipoServico] || o.tipoServico}, {brl(o.valorTotal)}, {o.status.toLowerCase()}</Typography>
          <Button href={`/documento/${o.id}`}>Documento</Button>
          {o.status === 'ORCAMENTO' && <>
            <Button onClick={() => decidir(o.id, 'aprovar')}>Aprovar</Button>
            <Button color="inherit" onClick={() => decidir(o.id, 'recusar')}>Recusar</Button>
          </>}
        </Paper>
      ))}
    </Stack>
  );
}
