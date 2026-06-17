const express = require('express');
const axios = require('axios');
const path = require('path');

const app = express();
const PORT = 3000;
const USER_SERVICE_URL = 'http://localhost:8081';

app.use(express.urlencoded({ extended: true }));
app.use(express.json());
app.use(express.static(path.join(__dirname, 'public')));

// GET / → serve index.html
app.get('/', (req, res) => {
  res.sendFile(path.join(__dirname, 'public', 'index.html'));
});

// POST /send-code → chama User Service e redireciona para /verify
app.post('/send-code', async (req, res) => {
  const { email } = req.body;

  if (!email) {
    return res.redirect('/?error=Email+é+obrigatório');
  }

  try {
    await axios.post(`${USER_SERVICE_URL}/auth/request-code`, { email });
    res.redirect(`/verify?email=${encodeURIComponent(email)}`);
  } catch (err) {
    const msg = err.response?.data?.message || 'Erro ao solicitar código. Tente novamente.';
    res.redirect(`/?error=${encodeURIComponent(msg)}`);
  }
});

// GET /verify → serve verify.html
app.get('/verify', (req, res) => {
  res.sendFile(path.join(__dirname, 'public', 'verify.html'));
});

// POST /verify-code → valida código no User Service
app.post('/verify-code', async (req, res) => {
  const { email, codigo } = req.body;

  if (!email || !codigo) {
    return res.redirect(`/verify?email=${encodeURIComponent(email)}&error=Preencha+todos+os+campos`);
  }

  try {
    const response = await axios.post(`${USER_SERVICE_URL}/auth/verify-code`, { email, codigo });
    const token = response.data?.token || null;

    // Retorna JSON para que o frontend possa armazenar no sessionStorage e redirecionar
    res.json({ success: true, token, message: response.data?.message });
  } catch (err) {
    const status = err.response?.status;
    const msg = err.response?.data?.message || 'Código inválido ou expirado.';

    if (status === 401) {
      res.status(401).json({ success: false, message: msg });
    } else {
      res.status(500).json({ success: false, message: 'Erro interno. Tente novamente.' });
    }
  }
});
// GET /register → serve register.html
app.get('/register', (req, res) => {
  res.sendFile(path.join(__dirname, 'public', 'register.html'));
});

// POST /register → envia para User Service com token JWT
app.post('/register', async (req, res) => {
  const { name, role } = req.body;
  const token = req.headers.authorization?.split(' ')[1] || req.body.token;

  try {
    await axios.post(`${USER_SERVICE_URL}/users/update-profile`,
        { name, role },
        { headers: { Authorization: `Bearer ${token}` } }
    );
    res.json({ success: true });
  } catch (err) {
    const msg = err.response?.data?.message || 'Erro ao atualizar perfil.';
    res.status(err.response?.status || 500).json({ message: msg });
  }
});

// GET /dashboard → serve dashboard.html
app.get('/dashboard', (req, res) => {
  res.sendFile(path.join(__dirname, 'public', 'dashboard.html'));
});

// GET /api/protected → proxy para User Service
app.get('/api/protected', async (req, res) => {
  const token = req.headers.authorization;
  try {
    const response = await axios.get(`${USER_SERVICE_URL}/users/test/customer`, {
      headers: { Authorization: token }
    });
    res.send(response.data);
  } catch (err) {
    res.status(err.response?.status || 500).send(err.response?.data || 'Erro.');
  }
});
app.listen(PORT, () => {
  console.log(`Frontend rodando em http://localhost:${PORT}`);
});
