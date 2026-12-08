
package Telas;

import AcessoDB.ModuloDbConecta;
import Modelos.SessaoUsuario;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import Modelos.GeradorRelatorio;

public class TelaIndTarefaProg extends javax.swing.JInternalFrame {

    private final TelaTarefa telaPrincipal;
    
    private void gerarRelatorioProg() {
        java.util.Map<String, String> resumo = new java.util.LinkedHashMap<>();
        resumo.put("Total Programadas", lblQtdTotalProg.getText());
        resumo.put("Concluídas no Prazo", lblQtdNoPrazo.getText());
        resumo.put("Fora do Prazo", lblQtdForaPrazo.getText());
        resumo.put("Taxa de Atendimento", lblTaxaCumprimento.getText());
        Modelos.GeradorRelatorio.exportarRelatorio(this, "Prazos e Tarefas Programadas", resumo, tblProgramadas);
    }
    
    public void exibirTutorialTela() {
        String textoTutorial = "<html>"
                + "<body style='width: 390px; font-family: Segoe UI, sans-serif;'>"
                + "<h2 style='color: #009966; margin-bottom: 5px;'>Guia - Tarefas Programadas</h2>"
                + "<p>Este indicador avalia o cumprimento dos prazos definidos por você ao criar tarefas:</p>"
                + "<hr>"
                + "<ol>"
                + "<li><b>Critério de Entrada:</b> Apenas tarefas cadastradas com <b>Data/Hora Limite de Finalização</b> aparecem nesta tela.</li>"
                + "<li><b>Atendimento ao Indicador:</b> Se você finalizar a tarefa antes ou até o prazo limite, ela conta como <b>Atende (No Prazo)</b>.</li>"
                + "<li><b>Fora do Prazo:</b> Tarefas concluídas após o horário limite — ou com prazo já expirado sem conclusão — contam como <b>Não Atende</b>.</li>"
                + "<li><b>Filtro e Barra de Taxa:</b> Use o filtro no topo para isolar atrasos e acompanhe seu percentual geral na barra inferior.</li>"
                + "</ol>"
                + "</body>"
                + "</html>";

        JOptionPane.showMessageDialog(this, textoTutorial, "Tutorial - Tarefas Programadas", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private Connection obterConexao() {
        if (telaPrincipal != null) {
            return telaPrincipal.getConexao();
        }
        return ModuloDbConecta.connector();
    }

    public void atualizarIndicadorProg() {
        int idUsuario = SessaoUsuario.getInstance().getIdUsuario();
        String filtro = cbFiltroStatus.getSelectedItem() != null ? cbFiltroStatus.getSelectedItem().toString() : "Todas";

        DefaultTableModel modelo = (DefaultTableModel) tblProgramadas.getModel();
        modelo.setRowCount(0);

        String sql = "SELECT t.id_tarefa, tp.nm_topico, t.nm_tarefa, "
                + "NULLIF(t.dt_previsao, '0000-00-00 00:00:00') AS dt_previsao_valida, "
                + "a.id_acao, a.tp_acao, NULLIF(a.dt_registro_acao, '0000-00-00 00:00:00') AS dt_acao "
                + "FROM t_tarefa t "
                + "INNER JOIN t_topico tp ON t.id_topico = tp.id_topico "
                + "LEFT JOIN t_acao a ON a.id_tarefa = t.id_tarefa "
                + "WHERE t.id_usuario = ? AND NULLIF(t.dt_previsao, '0000-00-00 00:00:00') IS NOT NULL "
                + "ORDER BY t.id_tarefa DESC, a.id_acao ASC";

        int totalProg = 0;
        int qtdNoPrazo = 0;
        int qtdForaPrazo = 0;

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        LocalDateTime agora = LocalDateTime.now();

        class RegistroProg {

            String topico;
            String tarefa;
            LocalDateTime prazoLimite;
            LocalDateTime dtFim;
            long segundosGastos;
            boolean emAndamento;
            boolean atende;
            String statusTexto;
        }

        java.util.List<RegistroProg> listaRegistros = new java.util.ArrayList<>();

        try (PreparedStatement pst = obterConexao().prepareStatement(sql)) {
            pst.setInt(1, idUsuario);
            try (ResultSet rs = pst.executeQuery()) {
                int idTarefaAtual = -1;
                String topicoAtual = null;
                String nomeTarefaAtual = null;
                LocalDateTime previsaoOriginal = null;
                java.time.Duration duracaoPrevistaFixa = null;
                LocalDateTime inicioCicloAtual = null;
                boolean teveAlgumaAcao = false;

                while (rs.next()) {
                    int idTarefa = rs.getInt("id_tarefa");
                    Timestamp tsPrev = rs.getTimestamp("dt_previsao_valida");
                    if (tsPrev == null) {
                        continue;
                    }

                    if (idTarefa != idTarefaAtual) {
                        if (idTarefaAtual != -1) {
                            if (inicioCicloAtual != null) {
                                RegistroProg reg = new RegistroProg();
                                reg.topico = topicoAtual;
                                reg.tarefa = nomeTarefaAtual;
                                reg.prazoLimite = (duracaoPrevistaFixa != null)
                                        ? inicioCicloAtual.plus(duracaoPrevistaFixa)
                                        : previsaoOriginal;
                                reg.dtFim = null;
                                reg.segundosGastos = Math.max(0, java.time.Duration.between(inicioCicloAtual, agora).getSeconds());
                                reg.emAndamento = true;
                                if (agora.isAfter(reg.prazoLimite)) {
                                    reg.atende = false;
                                    reg.statusTexto = "Não Atende";
                                } else {
                                    reg.atende = true;
                                    reg.statusTexto = "Em Andamento";
                                }
                                listaRegistros.add(reg);
                            } else if (!teveAlgumaAcao) {
                                RegistroProg reg = new RegistroProg();
                                reg.topico = topicoAtual;
                                reg.tarefa = nomeTarefaAtual;
                                reg.prazoLimite = previsaoOriginal;
                                reg.dtFim = null;
                                reg.segundosGastos = 0;
                                reg.emAndamento = true;
                                if (agora.isAfter(previsaoOriginal)) {
                                    reg.atende = false;
                                    reg.statusTexto = "Não Atende";
                                } else {
                                    reg.atende = true;
                                    reg.statusTexto = "Em Andamento";
                                }
                                listaRegistros.add(reg);
                            }
                        }

                        idTarefaAtual = idTarefa;
                        topicoAtual = rs.getString("nm_topico");
                        nomeTarefaAtual = rs.getString("nm_tarefa");
                        previsaoOriginal = tsPrev.toLocalDateTime();
                        duracaoPrevistaFixa = Modelos.GerenciadorLocal.obterDuracaoPrevista(idTarefa);
                        inicioCicloAtual = null;
                        teveAlgumaAcao = false;
                    }

                    String tpAcao = rs.getString("tp_acao");
                    Timestamp tsAcao = rs.getTimestamp("dt_acao");

                    if (tpAcao != null && tsAcao != null) {
                        teveAlgumaAcao = true;
                        LocalDateTime dtAcao = tsAcao.toLocalDateTime();

                        if ("Iniciada".equals(tpAcao)) {
                            inicioCicloAtual = dtAcao;
                            if (duracaoPrevistaFixa == null && previsaoOriginal.isAfter(dtAcao)) {
                                duracaoPrevistaFixa = java.time.Duration.between(dtAcao, previsaoOriginal);
                                Modelos.GerenciadorLocal.salvarDuracaoPrevista(idTarefa, duracaoPrevistaFixa);
                            }
                        } else if ("Finalizada".equals(tpAcao)) {
                            RegistroProg reg = new RegistroProg();
                            reg.topico = topicoAtual;
                            reg.tarefa = nomeTarefaAtual;
                            reg.dtFim = dtAcao;
                            reg.emAndamento = false;

                            if (inicioCicloAtual != null) {
                                reg.segundosGastos = Math.max(0, java.time.Duration.between(inicioCicloAtual, dtAcao).getSeconds());
                                if (duracaoPrevistaFixa != null && !duracaoPrevistaFixa.isZero()) {
                                    reg.prazoLimite = inicioCicloAtual.plus(duracaoPrevistaFixa);
                                    reg.atende = reg.segundosGastos <= duracaoPrevistaFixa.getSeconds();
                                } else {
                                    reg.prazoLimite = previsaoOriginal;
                                    reg.atende = !dtAcao.isAfter(previsaoOriginal);
                                }
                            } else {
                                reg.segundosGastos = 0;
                                reg.prazoLimite = previsaoOriginal;
                                reg.atende = !dtAcao.isAfter(previsaoOriginal);
                            }

                            reg.statusTexto = reg.atende ? "Atende" : "Não Atende";
                            listaRegistros.add(reg);

                            inicioCicloAtual = null;
                        }
                    }
                }

                if (idTarefaAtual != -1) {
                    if (inicioCicloAtual != null) {
                        RegistroProg reg = new RegistroProg();
                        reg.topico = topicoAtual;
                        reg.tarefa = nomeTarefaAtual;
                        reg.prazoLimite = (duracaoPrevistaFixa != null)
                                ? inicioCicloAtual.plus(duracaoPrevistaFixa)
                                : previsaoOriginal;
                        reg.dtFim = null;
                        reg.segundosGastos = Math.max(0, java.time.Duration.between(inicioCicloAtual, agora).getSeconds());
                        reg.emAndamento = true;
                        if (agora.isAfter(reg.prazoLimite)) {
                            reg.atende = false;
                            reg.statusTexto = "Não Atende";
                        } else {
                            reg.atende = true;
                            reg.statusTexto = "Em Andamento";
                        }
                        listaRegistros.add(reg);
                    } else if (!teveAlgumaAcao) {
                        RegistroProg reg = new RegistroProg();
                        reg.topico = topicoAtual;
                        reg.tarefa = nomeTarefaAtual;
                        reg.prazoLimite = previsaoOriginal;
                        reg.dtFim = null;
                        reg.segundosGastos = 0;
                        reg.emAndamento = true;
                        if (agora.isAfter(previsaoOriginal)) {
                            reg.atende = false;
                            reg.statusTexto = "Não Atende";
                        } else {
                            reg.atende = true;
                            reg.statusTexto = "Em Andamento";
                        }
                        listaRegistros.add(reg);
                    }
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erro ao carregar tarefas programadas: " + e.getMessage());
        }

        listaRegistros.sort((r1, r2) -> r2.prazoLimite.compareTo(r1.prazoLimite));

        for (RegistroProg reg : listaRegistros) {
            totalProg++;
            if (!reg.emAndamento && reg.atende) {
                qtdNoPrazo++;
            } else if (!reg.atende) {
                qtdForaPrazo++;
            }

            boolean exibir = false;
            if ("Todas".equals(filtro)) {
                exibir = true;
            } else if ("No Prazo (Atendidas)".equals(filtro) && !reg.emAndamento && reg.atende) {
                exibir = true;
            } else if ("Fora do Prazo (Não Atendidas)".equals(filtro) && !reg.atende) {
                exibir = true;
            } else if ("Em Andamento".equals(filtro) && reg.emAndamento && reg.atende) {
                exibir = true;
            }

            if (exibir) {
                long totalMin = reg.segundosGastos / 60;
                String tempoFmt = String.format("%dh %02dm", totalMin / 60, totalMin % 60);
                String dataFimTexto = (reg.dtFim != null) ? reg.dtFim.format(fmt) : "Não concluída";

                modelo.addRow(new Object[]{
                    reg.topico,
                    reg.tarefa,
                    reg.prazoLimite.format(fmt),
                    dataFimTexto,
                    tempoFmt,
                    reg.statusTexto
                });
            }
        }

        lblQtdTotalProg.setText(String.valueOf(totalProg));
        lblQtdNoPrazo.setText(String.valueOf(qtdNoPrazo));
        lblQtdForaPrazo.setText(String.valueOf(qtdForaPrazo));

        int avaliadas = qtdNoPrazo + qtdForaPrazo;
        double taxa = avaliadas > 0 ? ((double) qtdNoPrazo / avaliadas) * 100.0 : 0.0;
        lblTaxaCumprimento.setText(String.format("%.1f%%", taxa));
        pbTaxaPrazo.setValue((int) Math.round(taxa));
        pbTaxaPrazo.setString(String.format("Índice de Cumprimento de Prazo: %.1f%% (%d de %d avaliadas)", taxa, qtdNoPrazo, avaliadas));
    }
        
    public TelaIndTarefaProg(TelaTarefa telaPrincipal) {
        initComponents();
        this.telaPrincipal = telaPrincipal;
        lblMensagem.setText("Dica: Apenas tarefas criadas com Data/Hora Limite de Finalização entram neste indicador. Dúvidas aperte Ctrl + T");
        atualizarIndicadorProg();
    }


    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTituloProg = new javax.swing.JLabel();
        pnlTotalProg = new javax.swing.JPanel();
        lblP = new javax.swing.JLabel();
        lblQtdTotalProg = new javax.swing.JLabel();
        pnlNoPrazo = new javax.swing.JPanel();
        lblC = new javax.swing.JLabel();
        lblQtdNoPrazo = new javax.swing.JLabel();
        pnlForaPrazo = new javax.swing.JPanel();
        lblF = new javax.swing.JLabel();
        lblQtdForaPrazo = new javax.swing.JLabel();
        lblST = new javax.swing.JLabel();
        cbFiltroStatus = new javax.swing.JComboBox<>();
        pnlTaxaCumprimento = new javax.swing.JPanel();
        lblTA = new javax.swing.JLabel();
        lblTaxaCumprimento = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblProgramadas = new javax.swing.JTable();
        pbTaxaPrazo = new javax.swing.JProgressBar();
        btnVoltar = new javax.swing.JButton();
        lblMensagem = new javax.swing.JLabel();
        btnRelatorio = new javax.swing.JButton();

        setResizable(true);

        lblTituloProg.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblTituloProg.setForeground(new java.awt.Color(0, 51, 255));
        lblTituloProg.setText("Indicador de Prazos e Tarefas Programadas");

        pnlTotalProg.setBackground(new java.awt.Color(0, 51, 255));

        lblP.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblP.setForeground(new java.awt.Color(255, 255, 255));
        lblP.setText("Total Programadas");

        lblQtdTotalProg.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblQtdTotalProg.setForeground(new java.awt.Color(255, 255, 255));
        lblQtdTotalProg.setText("0");

        javax.swing.GroupLayout pnlTotalProgLayout = new javax.swing.GroupLayout(pnlTotalProg);
        pnlTotalProg.setLayout(pnlTotalProgLayout);
        pnlTotalProgLayout.setHorizontalGroup(
            pnlTotalProgLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTotalProgLayout.createSequentialGroup()
                .addContainerGap(37, Short.MAX_VALUE)
                .addGroup(pnlTotalProgLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlTotalProgLayout.createSequentialGroup()
                        .addComponent(lblP)
                        .addGap(29, 29, 29))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlTotalProgLayout.createSequentialGroup()
                        .addComponent(lblQtdTotalProg, javax.swing.GroupLayout.PREFERRED_SIZE, 62, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(38, 38, 38))))
        );
        pnlTotalProgLayout.setVerticalGroup(
            pnlTotalProgLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTotalProgLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblP)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblQtdTotalProg)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pnlNoPrazo.setBackground(new java.awt.Color(0, 153, 0));

        lblC.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblC.setForeground(new java.awt.Color(255, 255, 255));
        lblC.setText("Concluídas no Prazo");

        lblQtdNoPrazo.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblQtdNoPrazo.setForeground(new java.awt.Color(255, 255, 255));
        lblQtdNoPrazo.setText("0");

        javax.swing.GroupLayout pnlNoPrazoLayout = new javax.swing.GroupLayout(pnlNoPrazo);
        pnlNoPrazo.setLayout(pnlNoPrazoLayout);
        pnlNoPrazoLayout.setHorizontalGroup(
            pnlNoPrazoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlNoPrazoLayout.createSequentialGroup()
                .addGap(32, 32, 32)
                .addComponent(lblC)
                .addContainerGap(31, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlNoPrazoLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(lblQtdNoPrazo, javax.swing.GroupLayout.PREFERRED_SIZE, 78, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(22, 22, 22))
        );
        pnlNoPrazoLayout.setVerticalGroup(
            pnlNoPrazoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlNoPrazoLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblC)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblQtdNoPrazo)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pnlForaPrazo.setBackground(new java.awt.Color(204, 0, 0));

        lblF.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblF.setForeground(new java.awt.Color(255, 255, 255));
        lblF.setText("Fora do Prazo");

        lblQtdForaPrazo.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblQtdForaPrazo.setForeground(new java.awt.Color(255, 255, 255));
        lblQtdForaPrazo.setText("0");

        javax.swing.GroupLayout pnlForaPrazoLayout = new javax.swing.GroupLayout(pnlForaPrazo);
        pnlForaPrazo.setLayout(pnlForaPrazoLayout);
        pnlForaPrazoLayout.setHorizontalGroup(
            pnlForaPrazoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlForaPrazoLayout.createSequentialGroup()
                .addContainerGap(50, Short.MAX_VALUE)
                .addGroup(pnlForaPrazoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlForaPrazoLayout.createSequentialGroup()
                        .addComponent(lblF)
                        .addGap(47, 47, 47))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlForaPrazoLayout.createSequentialGroup()
                        .addComponent(lblQtdForaPrazo, javax.swing.GroupLayout.PREFERRED_SIZE, 89, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap())))
        );
        pnlForaPrazoLayout.setVerticalGroup(
            pnlForaPrazoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlForaPrazoLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblF)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblQtdForaPrazo)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        lblST.setText("Filtrar por Status:");

        cbFiltroStatus.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Todas", "No Prazo (Atendidas)", "Fora do Prazo (Não Atendidas)", "Em Andamento" }));
        cbFiltroStatus.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cbFiltroStatusActionPerformed(evt);
            }
        });

        pnlTaxaCumprimento.setBackground(new java.awt.Color(255, 102, 0));

        lblTA.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblTA.setForeground(new java.awt.Color(255, 255, 255));
        lblTA.setText("Taxa de Atendimento");

        lblTaxaCumprimento.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblTaxaCumprimento.setForeground(new java.awt.Color(255, 255, 255));
        lblTaxaCumprimento.setText("0,0%");

        javax.swing.GroupLayout pnlTaxaCumprimentoLayout = new javax.swing.GroupLayout(pnlTaxaCumprimento);
        pnlTaxaCumprimento.setLayout(pnlTaxaCumprimentoLayout);
        pnlTaxaCumprimentoLayout.setHorizontalGroup(
            pnlTaxaCumprimentoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTaxaCumprimentoLayout.createSequentialGroup()
                .addGap(25, 25, 25)
                .addComponent(lblTA)
                .addContainerGap(27, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlTaxaCumprimentoLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(lblTaxaCumprimento, javax.swing.GroupLayout.PREFERRED_SIZE, 95, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap())
        );
        pnlTaxaCumprimentoLayout.setVerticalGroup(
            pnlTaxaCumprimentoLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTaxaCumprimentoLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTA)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblTaxaCumprimento)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        tblProgramadas.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null}
            },
            new String [] {
                "Tópico", "Tarefa", "Prazo Limite", "Conclusão", "Tempo Gasto", "Status Indicador"
            }
        ));
        jScrollPane1.setViewportView(tblProgramadas);

        pbTaxaPrazo.setStringPainted(true);

        btnVoltar.setBackground(new java.awt.Color(255, 255, 204));
        btnVoltar.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        btnVoltar.setText("Voltar");
        btnVoltar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnVoltarActionPerformed(evt);
            }
        });

        lblMensagem.setText("Mensagem...");

        btnRelatorio.setBackground(new java.awt.Color(255, 102, 0));
        btnRelatorio.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnRelatorio.setText("Gerar Relatório");
        btnRelatorio.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRelatorioActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(lblTituloProg)
                .addGap(289, 289, 289))
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(102, 102, 102)
                        .addComponent(lblST)
                        .addGap(27, 27, 27)
                        .addComponent(cbFiltroStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 224, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(20, 20, 20)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane1, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 840, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(layout.createSequentialGroup()
                                .addGap(10, 10, 10)
                                .addComponent(pnlTotalProg, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(44, 44, 44)
                                .addComponent(pnlNoPrazo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(55, 55, 55)
                                .addComponent(pnlForaPrazo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(46, 46, 46)
                                .addComponent(pnlTaxaCumprimento, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addComponent(pbTaxaPrazo, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 840, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(lblMensagem))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(271, 271, 271)
                        .addComponent(btnRelatorio, javax.swing.GroupLayout.PREFERRED_SIZE, 144, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(43, 43, 43)
                        .addComponent(btnVoltar, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(43, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(24, 24, 24)
                .addComponent(lblTituloProg)
                .addGap(51, 51, 51)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblST)
                    .addComponent(cbFiltroStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(32, 32, 32)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(pnlTaxaCumprimento, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                            .addComponent(pnlForaPrazo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(pnlNoPrazo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addComponent(pnlTotalProg, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 46, Short.MAX_VALUE)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 176, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(pbTaxaPrazo, javax.swing.GroupLayout.PREFERRED_SIZE, 19, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 48, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnVoltar)
                    .addComponent(btnRelatorio))
                .addGap(58, 58, 58)
                .addComponent(lblMensagem)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cbFiltroStatusActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cbFiltroStatusActionPerformed
        // TODO add your handling code here:
        atualizarIndicadorProg();
    }//GEN-LAST:event_cbFiltroStatusActionPerformed

    private void btnVoltarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnVoltarActionPerformed
        // TODO add your handling code here:
        dispose();
    }//GEN-LAST:event_btnVoltarActionPerformed

    private void btnRelatorioActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRelatorioActionPerformed
        // TODO add your handling code here:
        gerarRelatorioProg();
    }//GEN-LAST:event_btnRelatorioActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnRelatorio;
    private javax.swing.JButton btnVoltar;
    private javax.swing.JComboBox<String> cbFiltroStatus;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblC;
    private javax.swing.JLabel lblF;
    private javax.swing.JLabel lblMensagem;
    private javax.swing.JLabel lblP;
    private javax.swing.JLabel lblQtdForaPrazo;
    private javax.swing.JLabel lblQtdNoPrazo;
    private javax.swing.JLabel lblQtdTotalProg;
    private javax.swing.JLabel lblST;
    private javax.swing.JLabel lblTA;
    private javax.swing.JLabel lblTaxaCumprimento;
    private javax.swing.JLabel lblTituloProg;
    private javax.swing.JProgressBar pbTaxaPrazo;
    private javax.swing.JPanel pnlForaPrazo;
    private javax.swing.JPanel pnlNoPrazo;
    private javax.swing.JPanel pnlTaxaCumprimento;
    private javax.swing.JPanel pnlTotalProg;
    private javax.swing.JTable tblProgramadas;
    // End of variables declaration//GEN-END:variables
}
