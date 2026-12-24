import React, { useEffect, useState } from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter, Routes, Route, NavLink, Navigate } from 'react-router-dom';
import { ThemeProvider, createTheme, CssBaseline, Box, Button, TextField, Stack, Alert, Paper, Typography, CircularProgress } from '@mui/material';
import { FileText, Users, LogOut } from 'lucide-react';
import logo from './assets/brand/farias_tech.svg';
import { api, erro } from './api';
import Clientes from './pages/Clientes';
import Orcamentos from './pages/Orcamentos';
import Documento from './pages/Documento';

const tema = createTheme({
  palette: { mode: 'dark', primary: { main: '#1677FF' }, background: { default: '#090D14', paper: '#141E2D' },
    text: { primary: '#F5F7FA', secondary: '#A6B2C2' }, divider: '#263449' },
  shape: { borderRadius: 8 },
  typography: { fontFamily: 'Barlow, Arial, sans-serif', h5: { fontWeight: 700 }, button: { textTransform: 'none', fontWeight: 600 } },
  components: { MuiPaper: { styleOverrides: { root: { backgroundImage: 'none', border: '1px solid #263449' } } } },
});

function Login({ entrar }) {
  const [msg, setMsg] = useState('');
  const [indo, setIndo] = useState(false);
  async function enviar(e) {
    e.preventDefault(); setIndo(true); setMsg('');
    try {
      await api.post('/auth/login', Object.fromEntries(new FormData(e.target)));
      entrar((await api.get('/auth/me')).data);
    } catch (x) { setMsg(erro(x)); }
    setIndo(false);
  }
  return (
    <Box sx={{ minHeight: '100vh', display: 'grid', placeItems: 'center', p: 2 }}>
      <Paper component="form" onSubmit={enviar} sx={{ p: 4, width: '100%', maxWidth: 380 }}>
        <Stack spacing={2}>
          <Box component="img" src={logo} alt="FariasTech" sx={{ width: 220, alignSelf: 'center' }} />
          {msg && <Alert severity="error">{msg}</Alert>}
          <TextField name="email" type="email" label="E-mail" required autoFocus />
          <TextField name="senha" type="password" label="Senha" required />
          <Button type="submit" variant="contained" size="large" disabled={indo}>Entrar</Button>
        </Stack>
      </Paper>
    </Box>
  );
}

function App() {
  const [user, setUser] = useState();
  useEffect(() => { api.get('/auth/me').then((r) => setUser(r.data)).catch(() => setUser(null)); }, []);
  if (user === undefined) return <CircularProgress sx={{ m: 4 }} />;
  if (!user) return <Login entrar={setUser} />;
  const sair = async () => { await api.post('/auth/logout'); setUser(null); };
  const item = (to, icone, nome) => (
    <Button component={NavLink} to={to} startIcon={icone} color="inherit"
      sx={{ justifyContent: 'flex-start', '&.active': { bgcolor: '#0D3B75', color: '#F5F7FA' } }}>{nome}</Button>
  );
  return (
    <Box sx={{ display: 'flex', flexDirection: { xs: 'column', md: 'row' }, minHeight: '100vh' }}>
      <Stack component="nav" direction={{ xs: 'row', md: 'column' }} spacing={1}
        sx={{ p: 2, width: { md: 230 }, flexShrink: 0, bgcolor: '#0F1724', flexWrap: 'wrap' }}>
        <Box component="img" src={logo} alt="FariasTech" sx={{ width: { xs: 72, md: 160 }, alignSelf: 'center' }} />
        {item('/orcamentos', <FileText size={18} />, 'Orçamentos')}
        {item('/clientes', <Users size={18} />, 'Clientes')}
        <Box sx={{ flex: 1 }} />
        <Typography variant="body2" color="text.secondary" sx={{ display: { xs: 'none', md: 'block' } }}>{user.email}</Typography>
        <Button onClick={sair} startIcon={<LogOut size={18} />} color="inherit">Sair</Button>
      </Stack>
      <Box component="main" sx={{ flex: 1, p: { xs: 2, md: 4 }, minWidth: 0 }}>
        <Routes>
          <Route path="/clientes" element={<Clientes />} />
          <Route path="/orcamentos" element={<Orcamentos />} />
          <Route path="/documento/:id" element={<Documento />} />
          <Route path="*" element={<Navigate to="/clientes" />} />
        </Routes>
      </Box>
    </Box>
  );
}
ReactDOM.createRoot(document.getElementById('root')).render(
  <ThemeProvider theme={tema}><CssBaseline /><BrowserRouter><App /></BrowserRouter></ThemeProvider>);
