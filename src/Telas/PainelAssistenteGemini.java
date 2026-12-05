package Telas;

import AcessoDB.ModuloDbConecta;
import Modelos.ConfigGemini;
import Modelos.SessaoUsuario;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.sql.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class PainelAssistenteGemini extends JPanel {

    private static final int TAMANHO_ICONE = 64;
    private static final int LARGURA_CHAT = 340;
    private static final int ALTURA_CHAT = 390;
    private static final int INTERVALO_RECONEXAO_MS = 60000; // 60s (sincronizado com IA.php)

    private static PainelAssistenteGemini instanciaUnica;

    private final BotaoRoboRedondo btnAvatarRobo;
    private final JPanel pnlChatExpandido;
    private final JLabel lblStatusChat;
    private final JTextArea txtChat;
    private final JTextField txtPergunta;
    private final JButton btnEnviar;

    private Point pontoCliqueTela;
    private Point posicaoInicialPainel;
    private boolean pressionado = false;
    private boolean arrastando = false;
    private boolean movidoManualmente = false;
    private boolean conectandoEmAndamento = false;
    private boolean saudacaoEnviada = false;

    private final javax.swing.Timer timerReconexao;

    private enum StatusIA {
        CONECTANDO, CONECTADO, OFFLINE
    }
    private StatusIA statusAtual = StatusIA.OFFLINE;

    public static PainelAssistenteGemini getInstancia() {
        if (instanciaUnica == null) {
            instanciaUnica = new PainelAssistenteGemini();
        }
        return instanciaUnica;
    }

    public boolean foiMovidoManualmente() {
        return movidoManualmente;
    }

    public PainelAssistenteGemini() {
        setLayout(new CardLayout());
        setOpaque(false);
        setSize(TAMANHO_ICONE, TAMANHO_ICONE);

        // Timer explícito (javax.swing.Timer) que só dispara se estiver OFFLINE
        timerReconexao = new javax.swing.Timer(INTERVALO_RECONEXAO_MS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (statusAtual == StatusIA.CONECTADO) {
                    timerReconexao.stop();
                    return;
                }
                if (statusAtual == StatusIA.OFFLINE && !conectandoEmAndamento) {
                    conectarAutomaticamente();
                }
            }
        });
        timerReconexao.setRepeats(true);

        // 1. Modo Recolhido: Ícone Redondo Único com Robô
        btnAvatarRobo = new BotaoRoboRedondo();
        btnAvatarRobo.setToolTipText("Assistente IA Gemini (Clique para conversar ou arraste)");

        MouseAdapter controladorIcone = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    pontoCliqueTela = e.getLocationOnScreen();
                    posicaoInicialPainel = getLocation();
                    pressionado = true;
                    arrastando = false;
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!pressionado || !SwingUtilities.isLeftMouseButton(e)) {
                    return;
                }
                if (getParent() != null && pontoCliqueTela != null) {
                    int dx = e.getLocationOnScreen().x - pontoCliqueTela.x;
                    int dy = e.getLocationOnScreen().y - pontoCliqueTela.y;

                    if (!arrastando && (Math.abs(dx) > 6 || Math.abs(dy) > 6)) {
                        arrastando = true;
                        movidoManualmente = true;
                    }

                    if (arrastando) {
                        moverDentroDoPai(posicaoInicialPainel.x + dx, posicaoInicialPainel.y + dy);
                    }
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (pressionado && SwingUtilities.isLeftMouseButton(e)) {
                    boolean foiCliqueSimples = !arrastando;
                    pressionado = false;
                    arrastando = false;
                    if (foiCliqueSimples) {
                        expandirChat();
                        // Só tenta conectar se estiver estritamente OFFLINE (nunca se já estiver CONECTADO)
                        if (statusAtual == StatusIA.OFFLINE && !conectandoEmAndamento) {
                            conectarAutomaticamente();
                        }
                    }
                }
            }
        };
        btnAvatarRobo.addMouseListener(controladorIcone);
        btnAvatarRobo.addMouseMotionListener(controladorIcone);

        // 2. Modo Expandido: Janela de Chat
        pnlChatExpandido = new JPanel(new BorderLayout());
        pnlChatExpandido.setBackground(Color.WHITE);
        pnlChatExpandido.setBorder(BorderFactory.createLineBorder(new Color(0, 51, 204), 2));

        JPanel pnlTopo = new JPanel(new BorderLayout(6, 0));
        pnlTopo.setBackground(new Color(0, 51, 204));
        pnlTopo.setBorder(new EmptyBorder(6, 10, 6, 8));
        pnlTopo.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));

        JLabel lblTitulo = new JLabel("Chronos IA");
        lblTitulo.setForeground(Color.WHITE);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 13));

        lblStatusChat = new JLabel("● Conectando...");
        lblStatusChat.setForeground(new Color(255, 165, 0)); // Laranja
        lblStatusChat.setFont(new Font("Segoe UI", Font.BOLD, 11));

        JPanel pnlEsqTopo = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pnlEsqTopo.setOpaque(false);
        pnlEsqTopo.add(lblTitulo);
        pnlEsqTopo.add(lblStatusChat);

        JButton btnRecolher = new JButton("—");
        btnRecolher.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnRecolher.setForeground(Color.WHITE);
        btnRecolher.setBackground(new Color(0, 80, 230));
        btnRecolher.setFocusPainted(false);
        btnRecolher.setMargin(new Insets(1, 7, 1, 7));
        btnRecolher.setToolTipText("Minimizar para ícone");
        btnRecolher.addActionListener(e -> recolherParaIcone());

        pnlTopo.add(pnlEsqTopo, BorderLayout.WEST);
        pnlTopo.add(btnRecolher, BorderLayout.EAST);

        // Arrastar pela barra superior do chat expandido
        MouseAdapter arrastarChat = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    pontoCliqueTela = e.getLocationOnScreen();
                    posicaoInicialPainel = getLocation();
                    pressionado = true;
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (pressionado && SwingUtilities.isLeftMouseButton(e) && getParent() != null && pontoCliqueTela != null) {
                    int dx = e.getLocationOnScreen().x - pontoCliqueTela.x;
                    int dy = e.getLocationOnScreen().y - pontoCliqueTela.y;
                    movidoManualmente = true;
                    moverDentroDoPai(posicaoInicialPainel.x + dx, posicaoInicialPainel.y + dy);
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressionado = false;
            }
        };
        pnlTopo.addMouseListener(arrastarChat);
        pnlTopo.addMouseMotionListener(arrastarChat);
        lblTitulo.addMouseListener(arrastarChat);
        lblTitulo.addMouseMotionListener(arrastarChat);

        pnlChatExpandido.add(pnlTopo, BorderLayout.NORTH);

        txtChat = new JTextArea();
        txtChat.setEditable(false);
        txtChat.setLineWrap(true);
        txtChat.setWrapStyleWord(true);
        txtChat.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtChat.setBackground(new Color(248, 250, 253));
        txtChat.setBorder(new EmptyBorder(6, 6, 6, 6));

        JPanel pnlInferior = new JPanel(new BorderLayout(4, 0));
        pnlInferior.setBorder(new EmptyBorder(6, 6, 6, 6));
        pnlInferior.setBackground(Color.WHITE);

        txtPergunta = new JTextField();
        txtPergunta.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtPergunta.addActionListener(e -> enviarPergunta());

        btnEnviar = new JButton("Enviar");
        btnEnviar.setBackground(new Color(0, 102, 204));
        btnEnviar.setForeground(Color.WHITE);
        btnEnviar.setFont(new Font("Segoe UI", Font.BOLD, 11));
        btnEnviar.addActionListener(e -> enviarPergunta());

        pnlInferior.add(txtPergunta, BorderLayout.CENTER);
        pnlInferior.add(btnEnviar, BorderLayout.EAST);

        pnlChatExpandido.add(new JScrollPane(txtChat), BorderLayout.CENTER);
        pnlChatExpandido.add(pnlInferior, BorderLayout.SOUTH);

        add(btnAvatarRobo, "ICONE");
        add(pnlChatExpandido, "CHAT");

        conectarAutomaticamente();
    }

    private void moverDentroDoPai(int novoX, int novoY) {
        Container pai = getParent();
        if (pai == null) {
            return;
        }
        int maxX = Math.max(0, pai.getWidth() - getWidth());
        int maxY = Math.max(0, pai.getHeight() - getHeight());
        setLocation(Math.max(0, Math.min(novoX, maxX)), Math.max(0, Math.min(novoY, maxY)));
        pai.repaint();
    }

    private void expandirChat() {
        int cantoDirX = getX() + TAMANHO_ICONE;
        int cantoInfY = getY() + TAMANHO_ICONE;

        setSize(LARGURA_CHAT, ALTURA_CHAT);
        moverDentroDoPai(cantoDirX - LARGURA_CHAT, cantoInfY - ALTURA_CHAT);

        ((CardLayout) getLayout()).show(this, "CHAT");
        revalidate();
        repaint();
        txtPergunta.requestFocusInWindow();
    }

    private void recolherParaIcone() {
        int cantoDirX = getX() + getWidth() - TAMANHO_ICONE;
        int cantoInfY = getY() + getHeight() - TAMANHO_ICONE;

        setSize(TAMANHO_ICONE, TAMANHO_ICONE);
        moverDentroDoPai(cantoDirX, cantoInfY);

        ((CardLayout) getLayout()).show(this, "ICONE");
        revalidate();
        if (getParent() != null) {
            getParent().repaint();
        }
    }

    private void atualizarStatusVisual(StatusIA novoStatus, String textoChat) {
        this.statusAtual = novoStatus;
        switch (novoStatus) {
            case CONECTANDO:
                lblStatusChat.setText("● Conectando...");
                lblStatusChat.setForeground(new Color(255, 165, 0)); // Laranja
                btnAvatarRobo.setToolTipText("IA Gemini: Conectando...");
                break;
            case CONECTADO:
                lblStatusChat.setText("● Conectado");
                lblStatusChat.setForeground(new Color(120, 255, 140)); // Verde
                btnAvatarRobo.setToolTipText("IA Gemini: Conectado (Clique para conversar)");
                timerReconexao.stop();
                break;
            case OFFLINE:
                lblStatusChat.setText("● Erro de conexão");
                lblStatusChat.setForeground(new Color(255, 95, 95)); // Vermelho
                btnAvatarRobo.setToolTipText("IA Gemini: Erro ao conectar (Nova tentativa em 60s...)");
                if (!timerReconexao.isRunning()) {
                    timerReconexao.start();
                }
                break;
        }
        if (textoChat != null) {
            txtChat.setText(textoChat);
        }
        btnAvatarRobo.repaint();
    }

    public final void conectarAutomaticamente() {
        // Se já está conectado ou tentando conectar, encerra imediatamente
        if (statusAtual == StatusIA.CONECTADO || conectandoEmAndamento) {
            timerReconexao.stop();
            return;
        }

        if (ConfigGemini.getApiKey().isEmpty()) {
            atualizarStatusVisual(StatusIA.OFFLINE,
                    "Assistente offline. Configure a constante API_KEY na classe Modelos.ConfigGemini.");
            return;
        }

        conectandoEmAndamento = true;
        atualizarStatusVisual(StatusIA.CONECTANDO, null);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                // 1. Testa conectividade leve (GET 15s/25s) igual ao IA.php sem gastar tokens
                if (!ConfigGemini.testarConexao()) {
                    throw new Exception("Falha no teste de conexão com a API Gemini.");
                }

                // 2. Gera saudação inicial apenas uma vez por sessão
                if (!saudacaoEnviada) {
                    String resumoUsuario = coletarDadosUsuarioLogado();
                    String promptInicial = "Você é a IA do aplicativo Chronos. Cumprimente o usuário pelo nome em 1 frase curta e dê 1 sugestão rápida baseada nos dados atuais dele:\n" + resumoUsuario;
                    return ConfigGemini.consultarGemini(promptInicial);
                }
                return null;
            }

            @Override
            protected void done() {
                conectandoEmAndamento = false;
                try {
                    String resposta = get();
                    if (resposta != null) {
                        saudacaoEnviada = true;
                        atualizarStatusVisual(StatusIA.CONECTADO, "Robô Chronos: " + resposta + "\n\n");
                    } else {
                        atualizarStatusVisual(StatusIA.CONECTADO, null);
                    }
                } catch (Exception ex) {
                    atualizarStatusVisual(StatusIA.OFFLINE,
                            "Sem conexão com a IA no momento. Nova tentativa automática em 60 segundos.\n");
                }
            }
        }.execute();
    }

    private void enviarPergunta() {
        String pergunta = txtPergunta.getText().trim();
        if (pergunta.isEmpty()) {
            return;
        }

        if (ConfigGemini.getApiKey().isEmpty()) {
            txtChat.append("Sistema: Chave da API não configurada em ConfigGemini.\n\n");
            return;
        }

        txtChat.append("Você: " + pergunta + "\n");
        txtPergunta.setText("");
        txtPergunta.setEnabled(false);
        btnEnviar.setEnabled(false);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                String dadosBancoUsuario = coletarDadosUsuarioLogado();
                String promptCompleto
                        = "REGRAS ESTRITAS:\n"
                        + "1. Você é o assistente oficial integrado ao aplicativo de gestão de tarefas Chronos.\n"
                        + "2. Responda APENAS perguntas relacionadas ao aplicativo Chronos, produtividade/sugestões de tarefas e aos dados do banco abaixo (que pertencem EXCLUSIVAMENTE ao usuário logado).\n"
                        + "3. NUNCA mencione nem acesse dados de outros usuários e recuse assuntos fora do contexto do aplicativo.\n"
                        + "4. Seja objetivo, claro e amigável.\n\n"
                        + "=== DADOS DO USUÁRIO LOGADO NO BANCO ===\n"
                        + dadosBancoUsuario
                        + "\n=== PERGUNTA DO USUÁRIO ===\n"
                        + pergunta;
                return ConfigGemini.consultarGemini(promptCompleto);
            }

            @Override
            protected void done() {
                try {
                    String resposta = get();
                    if (statusAtual != StatusIA.CONECTADO) {
                        atualizarStatusVisual(StatusIA.CONECTADO, null);
                    }
                    txtChat.append("Robô Chronos: " + resposta + "\n\n");
                    txtChat.setCaretPosition(txtChat.getDocument().getLength());
                } catch (Exception ex) {
                    atualizarStatusVisual(StatusIA.OFFLINE, null);
                    txtChat.append("⏱️ " + ex.getCause().getMessage() + "\n\n");
                } finally {
                    txtPergunta.setEnabled(true);
                    btnEnviar.setEnabled(true);
                    txtPergunta.requestFocus();
                }
            }
        }.execute();
    }

    private String coletarDadosUsuarioLogado() {
        int idUsuario = SessaoUsuario.getInstance().getIdUsuario();
        String nomeUsuario = SessaoUsuario.getInstance().getNomeUsuario();
        StringBuilder sb = new StringBuilder();
        sb.append("ID Usuário Logado: ").append(idUsuario)
                .append(" | Nome: ").append(nomeUsuario != null ? nomeUsuario : "Usuário").append("\n");

        if (idUsuario <= 0) {
            sb.append("Nenhum usuário autenticado.\n");
            return sb.toString();
        }

        String sql = "SELECT t.id_tarefa, tp.nm_topico, t.nm_tarefa, t.ds_tarefa, t.vl_tarefa, t.dt_criacao, t.dt_previsao, "
                + "(SELECT a.tp_acao FROM t_acao a WHERE a.id_tarefa = t.id_tarefa ORDER BY a.id_acao DESC LIMIT 1) AS ultimo_status, "
                + "COALESCE((SELECT SUM(TIMESTAMPDIFF(MINUTE, ("
                + "  SELECT a2.dt_registro_acao FROM t_acao a2 WHERE a2.id_tarefa = a.id_tarefa AND a2.tp_acao = 'Iniciada' AND a2.dt_registro_acao < a.dt_registro_acao ORDER BY a2.dt_registro_acao DESC LIMIT 1"
                + "), a.dt_registro_acao)) FROM t_acao a WHERE a.id_tarefa = t.id_tarefa AND a.tp_acao = 'Finalizada'), 0) AS minutos_gastos "
                + "FROM t_tarefa t INNER JOIN t_topico tp ON t.id_topico = tp.id_topico "
                + "WHERE t.id_usuario = ?";

        try (Connection conn = ModuloDbConecta.connector(); PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setInt(1, idUsuario);
            try (ResultSet rs = pst.executeQuery()) {
                int count = 0;
                while (rs.next()) {
                    count++;
                    String status = rs.getString("ultimo_status");
                    if (status == null) {
                        status = "Não iniciada";
                    }
                    sb.append(String.format("- Tarefa #%d [%s]: '%s' | Desc: '%s' | Valor: R$ %.2f | Prazo: %s | Status: %s | Tempo Gasto: %d min\n",
                            rs.getInt("id_tarefa"),
                            rs.getString("nm_topico"),
                            rs.getString("nm_tarefa"),
                            rs.getString("ds_tarefa") != null ? rs.getString("ds_tarefa") : "",
                            rs.getDouble("vl_tarefa"),
                            rs.getTimestamp("dt_previsao") != null ? rs.getTimestamp("dt_previsao").toString() : "Sem prazo",
                            status,
                            rs.getInt("minutos_gastos")
                    ));
                }
                if (count == 0) {
                    sb.append("Nenhuma tarefa cadastrada ainda para este usuário.\n");
                }
            }
        } catch (Exception e) {
            sb.append("Erro ao consultar tarefas do usuário: ").append(e.getMessage()).append("\n");
        }
        return sb.toString();
    }

    private class BotaoRoboRedondo extends JComponent {

        BotaoRoboRedondo() {
            setOpaque(false);
            setPreferredSize(new Dimension(TAMANHO_ICONE, TAMANHO_ICONE));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        public boolean contains(int x, int y) {
            double raio = TAMANHO_ICONE / 2.0;
            return Math.hypot(x - raio, y - raio) <= raio;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Sombra suave
            g2.setColor(new Color(0, 0, 0, 55));
            g2.fill(new Ellipse2D.Double(3, 4, w - 6, h - 6));

            // Círculo principal azul gradiente
            GradientPaint gp = new GradientPaint(0, 0, new Color(0, 90, 235), w, h, new Color(0, 40, 150));
            g2.setPaint(gp);
            g2.fill(new Ellipse2D.Double(2, 2, w - 6, h - 6));

            // Borda branca
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2.2f));
            g2.draw(new Ellipse2D.Double(2, 2, w - 6, h - 6));

            // --- Desenho do Robô ---
            int cx = (w - 2) / 2;
            int cy = (h - 2) / 2 + 2;

            // Antena
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(2f));
            g2.drawLine(cx, cy - 15, cx, cy - 21);
            g2.setColor(new Color(255, 165, 0));
            g2.fill(new Ellipse2D.Double(cx - 3, cy - 24, 6, 6));

            // Orelhas laterais
            g2.setColor(new Color(210, 225, 255));
            g2.fill(new RoundRectangle2D.Double(cx - 18, cy - 7, 4, 12, 3, 3));
            g2.fill(new RoundRectangle2D.Double(cx + 14, cy - 7, 4, 12, 3, 3));

            // Cabeça do robô
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(cx - 15, cy - 14, 30, 24, 9, 9));

            // Visor escuro
            g2.setColor(new Color(25, 35, 60));
            g2.fill(new RoundRectangle2D.Double(cx - 11, cy - 9, 22, 11, 5, 5));

            // Olhos brilhantes (ciano)
            g2.setColor(new Color(0, 230, 255));
            g2.fill(new Ellipse2D.Double(cx - 8, cy - 6, 5, 5));
            g2.fill(new Ellipse2D.Double(cx + 3, cy - 6, 5, 5));

            // Sorriso / grade da boca
            g2.setColor(new Color(120, 140, 180));
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawLine(cx - 6, cy + 6, cx + 6, cy + 6);

            // LED indicador de status no canto inferior direito do círculo
            Color corLed;
            if (statusAtual == StatusIA.CONECTADO) {
                corLed = new Color(0, 210, 80);    // Verde: Conectado
            } else if (statusAtual == StatusIA.CONECTANDO) {
                corLed = new Color(255, 140, 0);   // Laranja: Conectando
            } else {
                corLed = new Color(230, 40, 40);   // Vermelho: Erro / Offline
            }
            g2.setColor(corLed);
            g2.fill(new Ellipse2D.Double(w - 17, h - 17, 12, 12));
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new Ellipse2D.Double(w - 17, h - 17, 12, 12));

            g2.dispose();
        }
    }
}
