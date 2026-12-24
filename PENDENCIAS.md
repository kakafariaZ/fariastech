# Instruções para concluir o FariasTech

Leia README.md e a especificação original (FARIAS TECH, anexe junto). Regra atualizada: troca de LED de 32" a 42" = R$ 200.
O código existente NUNCA foi compilado nem executado: comece por `cd backend && mvn test`, suba a aplicação com o Neon e corrija os erros.

Depois, nesta ordem, testando cada etapa antes da próxima:
1. API de OS: listar, detalhar, transições de status (StatusOs) e histórico.
2. Pagamentos parciais, saldo pendente, resumo e relatórios financeiros.
3. Histórico do cliente, DTOs de orçamento, limite de tentativas de login, conflito de CPF, Swagger.
4. Frontend React + Vite em JavaScript com MUI, só modo escuro, paleta da especificação e logo em frontend/src/assets/brand/farias_tech.svg.
   Login (CSRF), clientes, orçamentos (atalhos do Mercado Livre), OS, financeiro, configurações.
5. Documento A4 em duas vias (@media print, @page), PDF e WhatsApp.
6. Dashboard com dados reais, gráficos Recharts e filtros.
7. Anexos em armazenamento compatível com S3.
8. Testes restantes, .env.example do frontend, README de deploy (Vercel com rewrite de /api; Render ou Railway).
