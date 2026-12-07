
package Telas;

import Modelos.SessaoUsuario;
import java.sql.*;
import javax.swing.JOptionPane;
import AcessoDB.ModuloDbConecta;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.GroupLayout;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.UIManager;

public class TelaTarefa extends javax.swing.JFrame {

    private Connection conexao = null;
    private int idTopicoAtual = 1;

    public void atualizarNomeUsuario() {
        nomeUsuario.setText(SessaoUsuario.getInstance().getNomeUsuario());
    }

    private JPanel criarCabecalhoColunas() {
        JPanel pnlCabecalho = new JPanel();
        pnlCabecalho.setBackground(new Color(230, 235, 242));
        pnlCabecalho.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, new Color(180, 190, 205)));
        pnlCabecalho.setPreferredSize(new Dimension(780, 32));

        Font fonteCabecalho = new Font("Segoe UI", Font.BOLD, 12);
        Color corTexto = new Color(40, 40, 40);

        JLabel lblColNomeDesc = new JLabel("Nome / Descrição");
        lblColNomeDesc.setFont(fonteCabecalho);
        lblColNomeDesc.setForeground(corTexto);

        JLabel lblColValor = new JLabel("Valor / Ganho Tempo");
        lblColValor.setFont(fonteCabecalho);
        lblColValor.setForeground(corTexto);

        JLabel lblColTempoPrazo = new JLabel("Tempo Decorrido / Tempo Prazo");
        lblColTempoPrazo.setFont(fonteCabecalho);
        lblColTempoPrazo.setForeground(corTexto);

        JLabel lblColAcoes = new JLabel("Ações");
        lblColAcoes.setFont(fonteCabecalho);
        lblColAcoes.setForeground(corTexto);

        GroupLayout layout = new GroupLayout(pnlCabecalho);
        pnlCabecalho.setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addGap(65, 65, 65)
                                .addComponent(lblColNomeDesc)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 145, Short.MAX_VALUE)
                                .addComponent(lblColValor)
                                .addGap(72, 72, 72)
                                .addComponent(lblColTempoPrazo)
                                .addGap(82, 82, 82)
                                .addComponent(lblColAcoes)
                                .addGap(108, 108, 108))
        );
        layout.setVerticalGroup(
                layout.createParallelGroup(GroupLayout.Alignment.LEADING)
                        .addGroup(GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                                .addContainerGap(7, Short.MAX_VALUE)
                                .addGroup(layout.createParallelGroup(GroupLayout.Alignment.BASELINE)
                                        .addComponent(lblColNomeDesc)
                                        .addComponent(lblColValor)
                                        .addComponent(lblColTempoPrazo)
                                        .addComponent(lblColAcoes))
                                .addGap(7, 7, 7))
        );

        pnlCabecalho.setVisible(true);
        return pnlCabecalho;
    }

    private void tutorial() {
        TelaAdicionarTarefa telaCadastroAberta = null;
        TelaVisaoGeral telaVisaoGeralAberta = null;
        TelaIndTarefaAcomp telaAcompAberta = null;
        TelaIndTarefaProg telaProgAberta = null;
        TelaIndTarefaValor telaValorAberta = null;

        for (javax.swing.JInternalFrame frame : desktopPane.getAllFrames()) {
            if (frame.isVisible()) {
                if (frame instanceof TelaAdicionarTarefa) {
                    telaCadastroAberta = (TelaAdicionarTarefa) frame;
                    break;
                } else if (frame instanceof TelaVisaoGeral) {
                    telaVisaoGeralAberta = (TelaVisaoGeral) frame;
                    break;
                } else if (frame instanceof TelaIndTarefaAcomp) {
                    telaAcompAberta = (TelaIndTarefaAcomp) frame;
                    break;
                } else if (frame instanceof TelaIndTarefaProg) {
                    telaProgAberta = (TelaIndTarefaProg) frame;
                    break;
                } else if (frame instanceof TelaIndTarefaValor) {
                    telaValorAberta = (TelaIndTarefaValor) frame;
                    break;
                }
            }
        }

        if (telaCadastroAberta != null) {
            telaCadastroAberta.exibirTutorialTela();
        } else if (telaVisaoGeralAberta != null) {
            telaVisaoGeralAberta.exibirTutorialTela();
        } else if (telaAcompAberta != null) {
            telaAcompAberta.exibirTutorialTela();
        } else if (telaProgAberta != null) {
            telaProgAberta.exibirTutorialTela();
        } else if (telaValorAberta != null) {
            telaValorAberta.exibirTutorialTela();
        } else {
            boolean possuiTarefas = false;

            for (java.awt.Component comp : pnlListaTarefas.getComponents()) {
                if (comp instanceof CardTarefa) {
                    possuiTarefas = true;
                    break;
                }
            }

            String textoTutorial = "<html><body style='width: 360px; font-family: Segoe UI, sans-serif;'>";

            if (possuiTarefas) {
                textoTutorial += "<h2 style='color: #107C41; margin-bottom: 5px;'>Guia de Gerenciamento de Tarefas</h2>"
                        + "<p>Muito bem! Você já tem tarefas listadas. Veja como interagir com elas:</p>"
                        + "<hr>"
                        + "<ol>"
                        + "<li><b>Iniciar Tarefa:</b> Clique no botão de ação dentro do card para iniciar a atividade.</li>"
                        + "<li><b>Prioridade Dinâmica:</b> Ao iniciar uma tarefa, ela é <b>movida automaticamente para o topo</b> da sua lista!</li>"
                        + "<li><b>Sincronização em Tempo Real:</b> Assim que você interage com uma tarefa, o seu gráfico na <b>Visão Geral</b> é atualizado instantaneamente.</li>"
                        + "<li><b>Atalho de Ajuda:</b> Lembre-se do <b>Ctrl + T</b> para abrir este guia rapidamente.</li>"
                        + "</ol>";
            } else {
                textoTutorial += "<h2 style='color: #2B579A; margin-bottom: 5px;'>Guia Rápido do Aplicativo</h2>"
                        + "<p>Olá, <b>" + nomeUsuario.getText() + "</b>! Veja como organizar sua rotina aqui:</p>"
                        + "<hr>"
                        + "<ol>"
                        + "<li><b>Navegar por Tópicos:</b> Clique nos botões do topo para filtrar suas tarefas por categoria.</li>"
                        + "<li><b>Criar Tarefas:</b> Clique no botão <b>'Criar Tarefa'</b> na parte inferior para abrir o formulário.</li>"
                        + "<li><b>Lista Dinâmica:</b> Se não houver tarefas no tópico, o app exibirá um aviso.</li>"
                        + "<li><b>Atalho Útil:</b> Pressione <b>Ctrl + T</b> em qualquer janela para ver a ajuda correspondente!</li>"
                        + "</ol>";
            }

            textoTutorial += "</body></html>";

            JOptionPane.showMessageDialog(this, textoTutorial, "Tutorial do Usuário", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    public void carregarTarefasDoBanco(int idTopico) {
        this.idTopicoAtual = idTopico;

        for (Component comp : pnlListaTarefas.getComponents()) {
            comp.setVisible(false);
        }
        pnlListaTarefas.removeAll();
        pnlListaTarefas.revalidate();

        try {
            if (conexao == null || conexao.isClosed()) {
                conexao = ModuloDbConecta.connector();
            }
        } catch (SQLException ex) {
            System.out.println("Erro ao checar conexão: " + ex.getMessage());
        }

        String sql = "SELECT * FROM t_tarefa WHERE id_usuario = ? AND id_topico = ?";

        try {
            PreparedStatement pstLocal = conexao.prepareStatement(sql);
            pstLocal.setInt(1, SessaoUsuario.getInstance().getIdUsuario());
            pstLocal.setInt(2, idTopico);
            boolean encontrouTarefas = false;

            java.util.List<CardTarefa> cardsAtivos = new java.util.ArrayList<>();
            java.util.List<CardTarefa> cardsOutros = new java.util.ArrayList<>();

            ResultSet rsLocal = pstLocal.executeQuery();
            while (rsLocal.next()) {
                encontrouTarefas = true;
                int id = rsLocal.getInt("id_tarefa");
                String nome = rsLocal.getString("nm_tarefa");
                String desc = rsLocal.getString("ds_tarefa");
                double valor = rsLocal.getDouble("vl_tarefa");

                Timestamp dtCriacao = null;
                Timestamp dtPrevisao = null;
                try {
                    dtCriacao = rsLocal.getTimestamp("dt_criacao");
                } catch (SQLException ignored) {
                }
                try {
                    dtPrevisao = rsLocal.getTimestamp("dt_previsao");
                } catch (SQLException ignored) {
                }

                CardTarefa card = new CardTarefa(this.getConexao(), id);
                card.setExibirDados(nome, desc, valor);
                card.setProgramacao(dtCriacao, dtPrevisao);

                card.setOnTarefaIniciadaListener(new CardTarefa.OnTarefaIniciadaListener() {
                    @Override
                    public void onTarefaIniciada(CardTarefa cardIniciado) {
                        pnlListaTarefas.remove(cardIniciado);
                        pnlListaTarefas.add(cardIniciado, 0);
                        pnlListaTarefas.revalidate();
                        pnlListaTarefas.repaint();

                        for (javax.swing.JInternalFrame frame : desktopPane.getAllFrames()) {
                            if (frame instanceof TelaVisaoGeral && frame.isVisible()) {
                                ((TelaVisaoGeral) frame).atualizarDashboard();
                                break;
                            }
                        }
                    }
                });
                card.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));

                if (card.isAtiva()) {
                    cardsAtivos.add(card);
                } else {
                    cardsOutros.add(card);
                }
            }

            // Adiciona primeiro todas as tarefas ativas, depois as demais
            for (CardTarefa card : cardsAtivos) {
                pnlListaTarefas.add(card);
            }
            for (CardTarefa card : cardsOutros) {
                pnlListaTarefas.add(card);
            }

            rsLocal.close();
            pstLocal.close();

            // Exibe o cabeçalho SOMENTE se o tópico possuir tarefas; caso contrário, oculta
            if (encontrouTarefas) {
                scrollPainelCards.setColumnHeaderView(criarCabecalhoColunas());
                pnlListaTarefas.add(javax.swing.Box.createVerticalGlue());
            } else {
                scrollPainelCards.setColumnHeaderView(null);
                javax.swing.JLabel lblAvisoVazio = new javax.swing.JLabel("Você não tem tarefas aqui. Clique em 'Criar Tarefa' para começar!");
                lblAvisoVazio.setFont(new java.awt.Font("Segoe UI", java.awt.Font.ITALIC, 14));
                lblAvisoVazio.setForeground(java.awt.Color.GRAY);
                lblAvisoVazio.setAlignmentX(Component.CENTER_ALIGNMENT);
                pnlListaTarefas.add(javax.swing.Box.createVerticalStrut(20));
                pnlListaTarefas.add(lblAvisoVazio);
            }

            pnlListaTarefas.revalidate();
            pnlListaTarefas.repaint();
            scrollPainelCards.revalidate();
            scrollPainelCards.repaint();

            // Garante que a barra de menu superior permaneça sempre visível
            if (getJMenuBar() != null) {
                getJMenuBar().setVisible(true);
                getJMenuBar().revalidate();
                getJMenuBar().repaint();
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erro ao carregar tarefas do tópico: " + e.getMessage());
        }
    }

    public void selecionarTopico(int numeroTopico) {
        this.idTopicoAtual = numeroTopico;
        carregarTarefasDoBanco(numeroTopico);
    }

    public Connection getConexao() {
        try {
            if (this.conexao == null || this.conexao.isClosed()) {
                this.conexao = ModuloDbConecta.connector();
            }
        } catch (SQLException e) {
            System.out.println("Erro ao reabrir conexão no Getter: " + e.getMessage());
        }
        return this.conexao;
    }

    private void configurarAssistenteIAUnico() {
        for (int camada : new int[]{
            JLayeredPane.DEFAULT_LAYER,
            JLayeredPane.PALETTE_LAYER,
            JLayeredPane.MODAL_LAYER,
            JLayeredPane.POPUP_LAYER,
            JLayeredPane.DRAG_LAYER
        }) {
            for (Component comp : desktopPane.getComponentsInLayer(camada)) {
                if (comp instanceof PainelAssistenteGemini) {
                    desktopPane.remove(comp);
                }
            }
        }

        PainelAssistenteGemini painelIA = PainelAssistenteGemini.getInstancia();
        desktopPane.add(painelIA, JLayeredPane.PALETTE_LAYER);

        int xInicial = desktopPane.getWidth() > 0 ? desktopPane.getWidth() - painelIA.getWidth() - 20 : 825;
        int yInicial = desktopPane.getHeight() > 0 ? desktopPane.getHeight() - painelIA.getHeight() - 20 : 545;
        painelIA.setLocation(Math.max(10, xInicial), Math.max(10, yInicial));
        painelIA.setVisible(true);

        desktopPane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (!painelIA.foiMovidoManualmente()) {
                    int x = Math.max(10, desktopPane.getWidth() - painelIA.getWidth() - 20);
                    int y = Math.max(10, desktopPane.getHeight() - painelIA.getHeight() - 20);
                    painelIA.setLocation(x, y);
                }
            }
        });

        desktopPane.revalidate();
        desktopPane.repaint();
    }

    public static void configurarIdiomaPortugues() {
        Locale.setDefault(new Locale("pt", "BR"));
        UIManager.put("OptionPane.yesButtonText", "Sim");
        UIManager.put("OptionPane.noButtonText", "Não");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");
        UIManager.put("OptionPane.okButtonText", "OK");
        UIManager.put("OptionPane.titleText", "Aviso");

        UIManager.put("FileChooser.openDialogTitleText", "Abrir");
        UIManager.put("FileChooser.saveDialogTitleText", "Salvar");
        UIManager.put("FileChooser.saveButtonText", "Salvar");
        UIManager.put("FileChooser.openButtonText", "Abrir");
        UIManager.put("FileChooser.cancelButtonText", "Cancelar");
        UIManager.put("FileChooser.lookInLabelText", "Examinar:");
        UIManager.put("FileChooser.saveInLabelText", "Salvar em:");
        UIManager.put("FileChooser.fileNameLabelText", "Nome do arquivo:");
        UIManager.put("FileChooser.filesOfTypeLabelText", "Arquivos do tipo:");
        UIManager.put("FileChooser.upFolderToolTipText", "Um nível acima");
        UIManager.put("FileChooser.homeFolderToolTipText", "Início");
        UIManager.put("FileChooser.newFolderToolTipText", "Nova pasta");
        UIManager.put("FileChooser.listViewButtonToolTipText", "Lista");
        UIManager.put("FileChooser.detailsViewButtonToolTipText", "Detalhes");
        UIManager.put("FileChooser.acceptAllFileFilterText", "Todos os arquivos");
    }

    public TelaTarefa() {
        configurarIdiomaPortugues();
        initComponents();

        configurarAssistenteIAUnico();

        lblMensagem.setText("Dica: Use Ctrl + T para abrir o tutorial desta lista. Ele muda quando você tem tarefas criadas!");

        if (SessaoUsuario.getInstance().getNomeUsuario() != null) {
            nomeUsuario.setText(SessaoUsuario.getInstance().getNomeUsuario());
        }

        conexao = ModuloDbConecta.connector();

        carregarTarefasDoBanco(idTopicoAtual);
    }

    
    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        desktopPane = new javax.swing.JDesktopPane();
        scrollPainelCards = new javax.swing.JScrollPane();
        pnlListaTarefas = new javax.swing.JPanel();
        btnEstudo = new javax.swing.JButton();
        btnCasa = new javax.swing.JButton();
        btnProjeto = new javax.swing.JButton();
        btnRotina = new javax.swing.JButton();
        btnTrabalho = new javax.swing.JButton();
        btnViagem = new javax.swing.JButton();
        btnLivro = new javax.swing.JButton();
        btnPesquisa = new javax.swing.JButton();
        btnOutro = new javax.swing.JButton();
        btnNovaTarefa = new javax.swing.JButton();
        lblFrase = new javax.swing.JLabel();
        nomeUsuario = new javax.swing.JLabel();
        lblMensagem = new javax.swing.JLabel();
        lblSelecionarTopico = new javax.swing.JLabel();
        lblSelecionarTopico1 = new javax.swing.JLabel();
        mnItens = new javax.swing.JMenuBar();
        MnConfiguracao = new javax.swing.JMenu();
        mnUsuario = new javax.swing.JMenuItem();
        mnTutorial = new javax.swing.JMenuItem();
        mnIndicadorTempo = new javax.swing.JMenu();
        mnIndicadorVG = new javax.swing.JMenuItem();
        mnMonitoramento = new javax.swing.JMenuItem();
        mnProgramadas = new javax.swing.JMenuItem();
        mnValor = new javax.swing.JMenuItem();
        Sair = new javax.swing.JMenu();
        mnSair = new javax.swing.JMenuItem();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("Minhas Tarefas");

        desktopPane.setBackground(new java.awt.Color(0, 102, 153));

        pnlListaTarefas.setLayout(new javax.swing.BoxLayout(pnlListaTarefas, javax.swing.BoxLayout.Y_AXIS));
        scrollPainelCards.setViewportView(pnlListaTarefas);

        btnEstudo.setText("Estudo");
        btnEstudo.addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent evt) {
                btnEstudoFocusGained(evt);
            }
        });
        btnEstudo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEstudoActionPerformed(evt);
            }
        });

        btnCasa.setText("Casa");
        btnCasa.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCasaActionPerformed(evt);
            }
        });

        btnProjeto.setText("Projeto");
        btnProjeto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProjetoActionPerformed(evt);
            }
        });

        btnRotina.setText("Rotina");
        btnRotina.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRotinaActionPerformed(evt);
            }
        });

        btnTrabalho.setText("Trabalho");
        btnTrabalho.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnTrabalhoActionPerformed(evt);
            }
        });

        btnViagem.setText("Viagem");
        btnViagem.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnViagemActionPerformed(evt);
            }
        });

        btnLivro.setText("Livro");
        btnLivro.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLivroActionPerformed(evt);
            }
        });

        btnPesquisa.setText("Pesquisa");
        btnPesquisa.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPesquisaActionPerformed(evt);
            }
        });

        btnOutro.setText("Outro");
        btnOutro.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOutroActionPerformed(evt);
            }
        });

        btnNovaTarefa.setText("Criar Tarefa");
        btnNovaTarefa.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNovaTarefaActionPerformed(evt);
            }
        });

        lblFrase.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblFrase.setForeground(new java.awt.Color(255, 255, 255));
        lblFrase.setText("Que tal criar uma tarefa?");

        nomeUsuario.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        nomeUsuario.setForeground(new java.awt.Color(255, 255, 255));
        nomeUsuario.setText("Usuario");

        lblMensagem.setFont(new java.awt.Font("Segoe UI", 2, 14)); // NOI18N
        lblMensagem.setForeground(new java.awt.Color(255, 255, 255));
        lblMensagem.setText("Tutorial Mensagem");

        lblSelecionarTopico.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblSelecionarTopico.setForeground(new java.awt.Color(255, 255, 255));
        lblSelecionarTopico.setText("Selecione um Tópico:");

        lblSelecionarTopico1.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblSelecionarTopico1.setForeground(new java.awt.Color(255, 255, 255));
        lblSelecionarTopico1.setText("Selecione um Tópico:");

        desktopPane.setLayer(scrollPainelCards, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(btnEstudo, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(btnCasa, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(btnProjeto, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(btnRotina, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(btnTrabalho, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(btnViagem, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(btnLivro, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(btnPesquisa, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(btnOutro, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(btnNovaTarefa, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(lblFrase, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(nomeUsuario, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(lblMensagem, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(lblSelecionarTopico, javax.swing.JLayeredPane.DEFAULT_LAYER);
        desktopPane.setLayer(lblSelecionarTopico1, javax.swing.JLayeredPane.DEFAULT_LAYER);

        javax.swing.GroupLayout desktopPaneLayout = new javax.swing.GroupLayout(desktopPane);
        desktopPane.setLayout(desktopPaneLayout);
        desktopPaneLayout.setHorizontalGroup(
            desktopPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(desktopPaneLayout.createSequentialGroup()
                .addGroup(desktopPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addGroup(desktopPaneLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(lblMensagem))
                    .addGroup(desktopPaneLayout.createSequentialGroup()
                        .addGap(19, 19, 19)
                        .addGroup(desktopPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(desktopPaneLayout.createSequentialGroup()
                                .addGap(297, 297, 297)
                                .addComponent(btnNovaTarefa, javax.swing.GroupLayout.PREFERRED_SIZE, 274, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(scrollPainelCards, javax.swing.GroupLayout.PREFERRED_SIZE, 878, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(desktopPaneLayout.createSequentialGroup()
                                .addGap(65, 65, 65)
                                .addComponent(btnEstudo)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(btnCasa)
                                .addGap(12, 12, 12)
                                .addComponent(btnProjeto)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(btnViagem)
                                .addGap(18, 18, 18)
                                .addComponent(btnRotina)
                                .addGap(18, 18, 18)
                                .addComponent(btnTrabalho)
                                .addGap(18, 18, 18)
                                .addComponent(btnPesquisa)
                                .addGap(18, 18, 18)
                                .addComponent(btnLivro, javax.swing.GroupLayout.PREFERRED_SIZE, 72, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addComponent(btnOutro))))
                    .addGroup(desktopPaneLayout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(lblFrase)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(nomeUsuario)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(lblSelecionarTopico1)
                        .addGap(345, 345, 345)))
                .addContainerGap(17, Short.MAX_VALUE))
            .addGroup(desktopPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(desktopPaneLayout.createSequentialGroup()
                    .addGap(0, 0, Short.MAX_VALUE)
                    .addComponent(lblSelecionarTopico)
                    .addGap(0, 0, Short.MAX_VALUE)))
        );
        desktopPaneLayout.setVerticalGroup(
            desktopPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(desktopPaneLayout.createSequentialGroup()
                .addGroup(desktopPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(desktopPaneLayout.createSequentialGroup()
                        .addContainerGap()
                        .addGroup(desktopPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(lblFrase)
                            .addComponent(nomeUsuario))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, desktopPaneLayout.createSequentialGroup()
                        .addContainerGap(17, Short.MAX_VALUE)
                        .addComponent(lblSelecionarTopico1)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)))
                .addGroup(desktopPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnCasa)
                    .addComponent(btnProjeto)
                    .addComponent(btnRotina)
                    .addComponent(btnTrabalho)
                    .addComponent(btnViagem)
                    .addComponent(btnLivro)
                    .addComponent(btnPesquisa)
                    .addComponent(btnEstudo)
                    .addComponent(btnOutro))
                .addGap(18, 18, 18)
                .addComponent(scrollPainelCards, javax.swing.GroupLayout.PREFERRED_SIZE, 451, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(btnNovaTarefa, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(25, 25, 25)
                .addComponent(lblMensagem)
                .addContainerGap())
            .addGroup(desktopPaneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(desktopPaneLayout.createSequentialGroup()
                    .addGap(0, 0, Short.MAX_VALUE)
                    .addComponent(lblSelecionarTopico)
                    .addGap(0, 0, Short.MAX_VALUE)))
        );

        btnNovaTarefa.getAccessibleContext().setAccessibleName("Clique aqui para Criar Tarefa");

        MnConfiguracao.setForeground(new java.awt.Color(0, 51, 255));
        MnConfiguracao.setText("Configurações");
        MnConfiguracao.setFont(new java.awt.Font("Segoe UI", 0, 15)); // NOI18N

        mnUsuario.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_U, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mnUsuario.setText("Conta");
        mnUsuario.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mnUsuarioActionPerformed(evt);
            }
        });
        MnConfiguracao.add(mnUsuario);

        mnTutorial.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_T, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mnTutorial.setText("Tutorial");
        mnTutorial.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mnTutorialActionPerformed(evt);
            }
        });
        MnConfiguracao.add(mnTutorial);

        mnItens.add(MnConfiguracao);
        MnConfiguracao.getAccessibleContext().setAccessibleDescription("");

        mnIndicadorTempo.setForeground(new java.awt.Color(255, 102, 0));
        mnIndicadorTempo.setText("Indicadores de Tempo");
        mnIndicadorTempo.setFont(new java.awt.Font("Segoe UI", 0, 15)); // NOI18N

        mnIndicadorVG.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_I, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mnIndicadorVG.setText("Visão Geral");
        mnIndicadorVG.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mnIndicadorVGActionPerformed(evt);
            }
        });
        mnIndicadorTempo.add(mnIndicadorVG);

        mnMonitoramento.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_M, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mnMonitoramento.setText("Monitoramento");
        mnMonitoramento.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mnMonitoramentoActionPerformed(evt);
            }
        });
        mnIndicadorTempo.add(mnMonitoramento);

        mnProgramadas.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_P, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mnProgramadas.setText("Programadas");
        mnProgramadas.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mnProgramadasActionPerformed(evt);
            }
        });
        mnIndicadorTempo.add(mnProgramadas);

        mnValor.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_V, java.awt.event.InputEvent.CTRL_DOWN_MASK));
        mnValor.setText("Valor Tempo");
        mnValor.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mnValorActionPerformed(evt);
            }
        });
        mnIndicadorTempo.add(mnValor);

        mnItens.add(mnIndicadorTempo);

        Sair.setText("Sair");
        Sair.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        Sair.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                SairActionPerformed(evt);
            }
        });

        mnSair.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F4, java.awt.event.InputEvent.ALT_DOWN_MASK));
        mnSair.setText("Exit");
        mnSair.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                mnSairActionPerformed(evt);
            }
        });
        Sair.add(mnSair);

        mnItens.add(Sair);

        setJMenuBar(mnItens);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(desktopPane)
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap(38, Short.MAX_VALUE)
                .addComponent(desktopPane, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );

        setSize(new java.awt.Dimension(934, 726));
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void mnSairActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnSairActionPerformed
        // TODO add your handling code here:
        int sairOK = JOptionPane.showConfirmDialog(null,"Você deseja realmente Sair?","ATENÇÂO !!!",JOptionPane.YES_NO_OPTION);
        if (sairOK == JOptionPane.YES_OPTION) {
            System.exit(0);
        }
    }//GEN-LAST:event_mnSairActionPerformed

    private void SairActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_SairActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_SairActionPerformed

    private void mnUsuarioActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnUsuarioActionPerformed
        TelaConta tlUsuario = null;

        // Verifica se a tela de Conta já está aberta no desktopPane
        for (javax.swing.JInternalFrame frame : desktopPane.getAllFrames()) {
            if (frame instanceof TelaConta) {
                tlUsuario = (TelaConta) frame;
                break;
            }
        }

        // Se não estiver aberta, cria uma nova instância e adiciona ao desktopPane
        if (tlUsuario == null) {
            tlUsuario = new TelaConta(this); // Passando 'this' caso seu construtor precise do parent
            desktopPane.add(tlUsuario);

            // Centraliza a janela interna no desktopPane
            int x = (desktopPane.getWidth() - tlUsuario.getWidth()) / 2;
            int y = (desktopPane.getHeight() - tlUsuario.getHeight()) / 2;
            tlUsuario.setLocation(x, y);
        }

        // Exibe e traz a tela para a frente
        tlUsuario.setVisible(true);
        try {
            tlUsuario.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }  
    }//GEN-LAST:event_mnUsuarioActionPerformed

    private void btnNovaTarefaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNovaTarefaActionPerformed
        // TODO add your handling code here:
        TelaAdicionarTarefa telaCadastro = null;

        for (javax.swing.JInternalFrame frame : desktopPane.getAllFrames()) {
            if (frame instanceof TelaAdicionarTarefa) {
                telaCadastro = (TelaAdicionarTarefa) frame;
                break;
            }
        }

        if (telaCadastro == null) {
            telaCadastro = new TelaAdicionarTarefa(this);
            desktopPane.add(telaCadastro);
        }

        telaCadastro.setTopicoSelecionado(idTopicoAtual);
        telaCadastro.setVisible(true);
        try {
            telaCadastro.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }//GEN-LAST:event_btnNovaTarefaActionPerformed

    private void btnEstudoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEstudoActionPerformed
        // TODO add your handling code here:
        selecionarTopico(1);
    }//GEN-LAST:event_btnEstudoActionPerformed

    private void btnCasaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCasaActionPerformed
        // TODO add your handling code here:
        selecionarTopico(2);
    }//GEN-LAST:event_btnCasaActionPerformed

    private void btnProjetoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnProjetoActionPerformed
        // TODO add your handling code here:
        selecionarTopico(3);
    }//GEN-LAST:event_btnProjetoActionPerformed

    private void btnRotinaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRotinaActionPerformed
        // TODO add your handling code here:
        selecionarTopico(4);
    }//GEN-LAST:event_btnRotinaActionPerformed

    private void btnTrabalhoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTrabalhoActionPerformed
        // TODO add your handling code here:
        selecionarTopico(5);
    }//GEN-LAST:event_btnTrabalhoActionPerformed

    private void btnViagemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnViagemActionPerformed
        // TODO add your handling code here:
        selecionarTopico(6);
    }//GEN-LAST:event_btnViagemActionPerformed

    private void btnLivroActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLivroActionPerformed
        // TODO add your handling code here:
        selecionarTopico(7);
    }//GEN-LAST:event_btnLivroActionPerformed

    private void btnPesquisaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPesquisaActionPerformed
        // TODO add your handling code here:
        selecionarTopico(8);
    }//GEN-LAST:event_btnPesquisaActionPerformed

    private void btnOutroActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOutroActionPerformed
        // TODO add your handling code here:
        selecionarTopico(9);
    }//GEN-LAST:event_btnOutroActionPerformed

    private void mnTutorialActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnTutorialActionPerformed
        // TODO add your handling code here:
        tutorial();
    }//GEN-LAST:event_mnTutorialActionPerformed

    private void mnIndicadorVGActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnIndicadorVGActionPerformed
        // TODO add your handling code here:
        TelaVisaoGeral tlVisao = null;

        for (javax.swing.JInternalFrame frame : desktopPane.getAllFrames()) {
            if (frame instanceof TelaVisaoGeral) {
                tlVisao = (TelaVisaoGeral) frame;
                break;
            }
        }

        if (tlVisao == null) {
            tlVisao = new TelaVisaoGeral();
            desktopPane.add(tlVisao);

            int x = (desktopPane.getWidth() - tlVisao.getWidth()) / 2;
            int y = (desktopPane.getHeight() - tlVisao.getHeight()) / 2;
            tlVisao.setLocation(x, y);
        }

        tlVisao.atualizarDashboard(); 
        tlVisao.setVisible(true);

        try {
            tlVisao.setSelected(true); 
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }//GEN-LAST:event_mnIndicadorVGActionPerformed

    private void btnEstudoFocusGained(java.awt.event.FocusEvent evt) {//GEN-FIRST:event_btnEstudoFocusGained
        // TODO add your handling code here:
    }//GEN-LAST:event_btnEstudoFocusGained

    private void mnMonitoramentoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnMonitoramentoActionPerformed
        // TODO add your handling code here:
        TelaIndTarefaAcomp tlMonitoramento = null;

        for (javax.swing.JInternalFrame frame : desktopPane.getAllFrames()) {
            if (frame instanceof TelaIndTarefaAcomp) {
                tlMonitoramento = (TelaIndTarefaAcomp) frame;
                break;
            }
        }

        if (tlMonitoramento == null) {
            tlMonitoramento = new TelaIndTarefaAcomp(this); 
            desktopPane.add(tlMonitoramento);

            // Centraliza a janela interna no desktopPane
            int x = (desktopPane.getWidth() - tlMonitoramento.getWidth()) / 2;
            int y = (desktopPane.getHeight() - tlMonitoramento.getHeight()) / 2;
            tlMonitoramento.setLocation(x, y);
        }

        // Exibe e traz a tela para a frente
        tlMonitoramento.setVisible(true);
        try {
            tlMonitoramento.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }  
    }//GEN-LAST:event_mnMonitoramentoActionPerformed

    private void mnProgramadasActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnProgramadasActionPerformed
        // TODO add your handling code here:
        TelaIndTarefaProg tlProgamada = null;

        for (javax.swing.JInternalFrame frame : desktopPane.getAllFrames()) {
            if (frame instanceof TelaIndTarefaProg) {
                tlProgamada = (TelaIndTarefaProg) frame;
                break;
            }
        }

        if (tlProgamada == null) {
            tlProgamada = new TelaIndTarefaProg(this); 
            desktopPane.add(tlProgamada);

            // Centraliza a janela interna no desktopPane
            int x = (desktopPane.getWidth() - tlProgamada.getWidth()) / 2;
            int y = (desktopPane.getHeight() - tlProgamada.getHeight()) / 2;
            tlProgamada.setLocation(x, y);
        }

        // Exibe e traz a tela para a frente
        tlProgamada.setVisible(true);
        try {
            tlProgamada.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }//GEN-LAST:event_mnProgramadasActionPerformed

    private void mnValorActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_mnValorActionPerformed
        // TODO add your handling code here:
        TelaIndTarefaValor tlValor = null;

        for (javax.swing.JInternalFrame frame : desktopPane.getAllFrames()) {
            if (frame instanceof TelaIndTarefaValor) {
                tlValor = (TelaIndTarefaValor) frame;
                break;
            }
        }

        if (tlValor == null) {
            tlValor = new TelaIndTarefaValor(this); 
            desktopPane.add(tlValor);

            // Centraliza a janela interna no desktopPane
            int x = (desktopPane.getWidth() - tlValor.getWidth()) / 2;
            int y = (desktopPane.getHeight() - tlValor.getHeight()) / 2;
            tlValor.setLocation(x, y);
        }

        // Exibe e traz a tela para a frente
        tlValor.setVisible(true);
        try {
            tlValor.setSelected(true);
        } catch (java.beans.PropertyVetoException e) {
            e.printStackTrace();
        }
    }//GEN-LAST:event_mnValorActionPerformed

    public static void main(String args[]) {
        configurarIdiomaPortugues();
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException | javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(TelaTarefa.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }

        java.awt.EventQueue.invokeLater(() -> {
            new TelaTarefa().setVisible(true);
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JMenu MnConfiguracao;
    private javax.swing.JMenu Sair;
    private javax.swing.JButton btnCasa;
    private javax.swing.JButton btnEstudo;
    private javax.swing.JButton btnLivro;
    private javax.swing.JButton btnNovaTarefa;
    private javax.swing.JButton btnOutro;
    private javax.swing.JButton btnPesquisa;
    private javax.swing.JButton btnProjeto;
    private javax.swing.JButton btnRotina;
    private javax.swing.JButton btnTrabalho;
    private javax.swing.JButton btnViagem;
    private javax.swing.JDesktopPane desktopPane;
    private javax.swing.JLabel lblFrase;
    private javax.swing.JLabel lblMensagem;
    private javax.swing.JLabel lblSelecionarTopico;
    private javax.swing.JLabel lblSelecionarTopico1;
    private javax.swing.JMenu mnIndicadorTempo;
    private javax.swing.JMenuItem mnIndicadorVG;
    private javax.swing.JMenuBar mnItens;
    private javax.swing.JMenuItem mnMonitoramento;
    private javax.swing.JMenuItem mnProgramadas;
    private javax.swing.JMenuItem mnSair;
    private javax.swing.JMenuItem mnTutorial;
    private javax.swing.JMenuItem mnUsuario;
    private javax.swing.JMenuItem mnValor;
    private javax.swing.JLabel nomeUsuario;
    private javax.swing.JPanel pnlListaTarefas;
    private javax.swing.JScrollPane scrollPainelCards;
    // End of variables declaration//GEN-END:variables
}
