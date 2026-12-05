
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

        String sql = "SELECT t.id_tarefa, tp.nm_topico, t.nm_tarefa, t.dt_previsao, "
                + "(SELECT a.dt_registro_acao FROM t_acao a WHERE a.id_tarefa = t.id_tarefa AND a.tp_acao = 'Finalizada' ORDER BY a.id_acao DESC LIMIT 1) AS dt_finalizada, "
                + "COALESCE((SELECT SUM(TIMESTAMPDIFF(MINUTE, ("
                + "   SELECT a2.dt_registro_acao FROM t_acao a2 WHERE a2.id_tarefa = a.id_tarefa AND a2.tp_acao = 'Iniciada' AND a2.dt_registro_acao < a.dt_registro_acao ORDER BY a2.dt_registro_acao DESC LIMIT 1"
                + "), a.dt_registro_acao)) FROM t_acao a WHERE a.id_tarefa = t.id_tarefa AND a.tp_acao = 'Finalizada'), 0) AS tempo_min "
                + "FROM t_tarefa t INNER JOIN t_topico tp ON t.id_topico = tp.id_topico "
                + "WHERE t.id_usuario = ? AND t.dt_previsao IS NOT NULL "
                + "ORDER BY t.dt_previsao DESC";

        int totalProg = 0;
        int qtdNoPrazo = 0;
        int qtdForaPrazo = 0;

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        LocalDateTime agora = LocalDateTime.now();

        try (PreparedStatement pst = obterConexao().prepareStatement(sql)) {
            pst.setInt(1, idUsuario);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    totalProg++;
                    String topico = rs.getString("nm_topico");
                    String tarefa = rs.getString("nm_tarefa");
                    Timestamp tsPrev = rs.getTimestamp("dt_previsao");
                    Timestamp tsFim = rs.getTimestamp("dt_finalizada");
                    int tempoMin = rs.getInt("tempo_min");

                    LocalDateTime prazo = tsPrev.toLocalDateTime();
                    String statusTexto;
                    String dataFimTexto;
                    boolean atende;

                    if (tsFim != null) {
                        LocalDateTime fim = tsFim.toLocalDateTime();
                        dataFimTexto = fim.format(fmt);
                        if (!fim.isAfter(prazo)) {
                            qtdNoPrazo++;
                            statusTexto = "Atende (Concluída no Prazo)";
                            atende = true;
                        } else {
                            qtdForaPrazo++;
                            statusTexto = "Não Atende (Concluída Atrasada)";
                            atende = false;
                        }
                    } else {
                        dataFimTexto = "Não concluída";
                        if (agora.isAfter(prazo)) {
                            qtdForaPrazo++;
                            statusTexto = "Não Atende (Prazo Expirado)";
                            atende = false;
                        } else {
                            statusTexto = "Em Andamento (Dentro do Prazo)";
                            atende = true;
                        }
                    }

                    boolean exibir = false;
                    if ("Todas".equals(filtro)) {
                        exibir = true;
                    } else if ("No Prazo (Atendidas)".equals(filtro) && tsFim != null && atende) {
                        exibir = true;
                    } else if ("Fora do Prazo (Não Atendidas)".equals(filtro) && !atende) {
                        exibir = true;
                    } else if ("Em Andamento".equals(filtro) && tsFim == null && atende) {
                        exibir = true;
                    }

                    if (exibir) {
                        String tempoFmt = String.format("%dh %02dm", tempoMin / 60, tempoMin % 60);
                        modelo.addRow(new Object[]{
                            topico,
                            tarefa,
                            prazo.format(fmt),
                            dataFimTexto,
                            tempoFmt,
                            statusTexto
                        });
                    }
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erro ao carregar tarefas programadas: " + e.getMessage());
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
        lblMensagem.setText("Dica: Apenas tarefas criadas com Data/Hora Limite de Finalização entram neste indicador.");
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
