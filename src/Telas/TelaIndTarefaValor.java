
package Telas;

import AcessoDB.ModuloDbConecta;
import Modelos.GeradorRelatorio;
import Modelos.SessaoUsuario;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;

public class TelaIndTarefaValor extends javax.swing.JInternalFrame {
    
    private final TelaTarefa telaPrincipal;
    
    public void exibirTutorialTela() {
        String textoTutorial = "<html>"
                + "<body style='width: 390px; font-family: Segoe UI, sans-serif;'>"
                + "<h2 style='color: #FF6600; margin-bottom: 5px;'>Guia - Valor e Ganho por Hora</h2>"
                + "<p>Descubra quanto vale cada hora investida nas suas atividades:</p>"
                + "<hr>"
                + "<ol>"
                + "<li><b>Tarefas Consideradas:</b> Entram no cálculo todas as tarefas em que você preencheu um <b>Valor</b> maior que zero (ex: R$ 100,00).</li>"
                + "<li><b>Cálculo da Hora Técnica:</b> Se uma tarefa vale R$ 100,00 e você a concluiu em 5 horas, seu ganho será exatamente <b>R$ 20,00/h</b>.</li>"
                + "<li><b>Escopo de Análise:</b> Alterne entre <b>Todas as Tarefas com Valor</b> ou apenas o tópico <b>Trabalho</b>.</li>"
                + "<li><b>Ranking Visual:</b> O gráfico inferior destaca as 5 tarefas com maior retorno financeiro por hora (R$/h).</li>"
                + "</ol>"
                + "</body>"
                + "</html>";

        JOptionPane.showMessageDialog(this, textoTutorial, "Tutorial - Valor por Hora", JOptionPane.INFORMATION_MESSAGE);
    }

    private Connection obterConexao() {
        if (telaPrincipal != null) {
            return telaPrincipal.getConexao();
        }
        return ModuloDbConecta.connector();
    }

    public void atualizarIndicadorValor() {
        int idUsuario = SessaoUsuario.getInstance().getIdUsuario();
        String escopo = cbEscopoValor.getSelectedItem() != null
                ? cbEscopoValor.getSelectedItem().toString()
                : "Todas as Tarefas com Valor";

        boolean apenasTrabalho = "Apenas Tópico Trabalho".equals(escopo);

        DefaultTableModel modelo = (DefaultTableModel) tblValorTarefas.getModel();
        modelo.setRowCount(0);
        pnlGraficoValor.removeAll();

        String sql = "SELECT t.id_tarefa, tp.nm_topico, t.nm_tarefa, t.vl_tarefa, "
                + "COUNT(a.id_acao) AS ciclos, "
                + "COALESCE(SUM(TIMESTAMPDIFF(SECOND, ("
                + "  SELECT a2.dt_registro_acao FROM t_acao a2 "
                + "  WHERE a2.id_tarefa = a.id_tarefa AND a2.tp_acao = 'Iniciada' AND a2.dt_registro_acao < a.dt_registro_acao "
                + "  ORDER BY a2.dt_registro_acao DESC LIMIT 1"
                + "), a.dt_registro_acao)), 0) AS seg_total "
                + "FROM t_tarefa t "
                + "INNER JOIN t_topico tp ON t.id_topico = tp.id_topico "
                + "LEFT JOIN t_acao a ON a.id_tarefa = t.id_tarefa AND a.tp_acao = 'Finalizada' "
                + "WHERE t.id_usuario = ? AND t.vl_tarefa > 0 "
                + (apenasTrabalho ? "AND t.id_topico = 5 " : "")
                + "GROUP BY t.id_tarefa, tp.nm_topico, t.nm_tarefa, t.vl_tarefa "
                + "ORDER BY t.vl_tarefa DESC";

        double somaValores = 0.0;
        long somaSegundos = 0L;
        List<Object[]> rankingGanhoHora = new ArrayList<>();

        try (PreparedStatement pst = obterConexao().prepareStatement(sql)) {
            pst.setInt(1, idUsuario);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    String topico = rs.getString("nm_topico");
                    String tarefa = rs.getString("nm_tarefa");
                    double valor = rs.getDouble("vl_tarefa");
                    int ciclos = rs.getInt("ciclos");
                    long segTotal = Math.max(0, rs.getLong("seg_total"));

                    somaValores += valor;
                    somaSegundos += segTotal;

                    double horasTarefa = segTotal / 3600.0;
                    double ganhoHora = horasTarefa > 0 ? (valor / horasTarefa) : 0.0;

                    int minTot = (int) (segTotal / 60);
                    String tempoFmt = String.format("%dh %02dm", minTot / 60, minTot % 60);

                    modelo.addRow(new Object[]{
                        topico,
                        tarefa,
                        String.format("R$ %.2f", valor),
                        ciclos,
                        tempoFmt,
                        horasTarefa > 0 ? String.format("R$ %.2f/h", ganhoHora) : "Aguardando conclusão"
                    });

                    if (horasTarefa > 0) {
                        rankingGanhoHora.add(new Object[]{tarefa, (int) Math.round(ganhoHora), ganhoHora});
                    }
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erro ao calcular indicador de valor: " + e.getMessage());
        }

        double horasTotais = somaSegundos / 3600.0;
        double ganhoMedioHora = horasTotais > 0 ? (somaValores / horasTotais) : 0.0;
        int minGeral = (int) (somaSegundos / 60);

        lblValorTotalGeral.setText(String.format("R$ %.2f", somaValores));
        lblTempoTotalValor.setText(String.format("%dh %02dm", minGeral / 60, minGeral % 60));
        lblMediaGanhoHora.setText(String.format("R$ %.2f / h", ganhoMedioHora));

        rankingGanhoHora.sort((o1, o2) -> Double.compare((double) o2[2], (double) o1[2]));
        double maxGanho = rankingGanhoHora.isEmpty() ? 0 : (double) rankingGanhoHora.get(0)[2];

        int limite = Math.min(5, rankingGanhoHora.size());
        for (int i = 0; i < limite; i++) {
            Object[] item = rankingGanhoHora.get(i);
            String nome = (String) item[0] + String.format(" (R$ %.2f/h)", (double) item[2]);
            int valorInt = (int) item[1];
            double proporcao = maxGanho > 0 ? ((double) item[2] / maxGanho) : 0;

            Modelos.ComponenteBarraGrafico barra = new Modelos.ComponenteBarraGrafico(nome, valorInt, proporcao);
            pnlGraficoValor.add(barra);
        }

        pnlGraficoValor.revalidate();
        pnlGraficoValor.repaint();
    }

    private void gerarRelatorioValor() {
        Map<String, String> resumo = new LinkedHashMap<>();
        resumo.put("Escopo", cbEscopoValor.getSelectedItem() != null ? cbEscopoValor.getSelectedItem().toString() : "Todas");
        resumo.put("Valor Total Registrado", lblValorTotalGeral.getText());
        resumo.put("Tempo Total Investido", lblTempoTotalValor.getText());
        resumo.put("Ganho Médio por Hora", lblMediaGanhoHora.getText());
        GeradorRelatorio.exportarRelatorio(this, "Rentabilidade e Ganho por Hora", resumo, tblValorTarefas);
    }

    public TelaIndTarefaValor(TelaTarefa telaPrincipal) {
        initComponents();
        this.telaPrincipal = telaPrincipal;
        lblMensagem.setText("Dica: Ex: Tarefa de R$ 100,00 concluída em 5h resulta em R$ 20,00/h. Dúvidas aperte Ctrl + T");
        atualizarIndicadorValor();
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTituloValor = new javax.swing.JLabel();
        lblST = new javax.swing.JLabel();
        cbEscopoValor = new javax.swing.JComboBox<>();
        pnlValorTotal = new javax.swing.JPanel();
        lblPR = new javax.swing.JLabel();
        lblValorTotalGeral = new javax.swing.JLabel();
        pnlHorasValor = new javax.swing.JPanel();
        lblCT = new javax.swing.JLabel();
        lblTempoTotalValor = new javax.swing.JLabel();
        pnlGanhoHora = new javax.swing.JPanel();
        lblGG = new javax.swing.JLabel();
        lblMediaGanhoHora = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblValorTarefas = new javax.swing.JTable();
        pnlGraficoValor = new javax.swing.JPanel();
        btnVoltar = new javax.swing.JButton();
        lblMensagem = new javax.swing.JLabel();
        btnRelatorio = new javax.swing.JButton();

        setResizable(true);

        lblTituloValor.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblTituloValor.setForeground(new java.awt.Color(0, 51, 255));
        lblTituloValor.setText("Indicador de Rentabilidade e Ganho por Hora");

        lblST.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblST.setText("Escopo de Cálculo:");

        cbEscopoValor.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Apenas Tópico Trabalho", "Todas as Tarefas com Valor" }));
        cbEscopoValor.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cbEscopoValorActionPerformed(evt);
            }
        });

        pnlValorTotal.setBackground(new java.awt.Color(0, 153, 0));

        lblPR.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblPR.setForeground(new java.awt.Color(255, 255, 255));
        lblPR.setText("Valor Total Registrado");

        lblValorTotalGeral.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblValorTotalGeral.setForeground(new java.awt.Color(255, 255, 255));
        lblValorTotalGeral.setText("R$ 0,00");

        javax.swing.GroupLayout pnlValorTotalLayout = new javax.swing.GroupLayout(pnlValorTotal);
        pnlValorTotal.setLayout(pnlValorTotalLayout);
        pnlValorTotalLayout.setHorizontalGroup(
            pnlValorTotalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlValorTotalLayout.createSequentialGroup()
                .addGroup(pnlValorTotalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlValorTotalLayout.createSequentialGroup()
                        .addGap(53, 53, 53)
                        .addComponent(lblValorTotalGeral, javax.swing.GroupLayout.PREFERRED_SIZE, 144, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(pnlValorTotalLayout.createSequentialGroup()
                        .addGap(45, 45, 45)
                        .addComponent(lblPR)))
                .addContainerGap(20, Short.MAX_VALUE))
        );
        pnlValorTotalLayout.setVerticalGroup(
            pnlValorTotalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlValorTotalLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblPR)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblValorTotalGeral)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pnlHorasValor.setBackground(new java.awt.Color(0, 51, 255));

        lblCT.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblCT.setForeground(new java.awt.Color(255, 255, 255));
        lblCT.setText("Tempo Total Investido");

        lblTempoTotalValor.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblTempoTotalValor.setForeground(new java.awt.Color(255, 255, 255));
        lblTempoTotalValor.setText("0h 00m");

        javax.swing.GroupLayout pnlHorasValorLayout = new javax.swing.GroupLayout(pnlHorasValor);
        pnlHorasValor.setLayout(pnlHorasValorLayout);
        pnlHorasValorLayout.setHorizontalGroup(
            pnlHorasValorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHorasValorLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(lblCT, javax.swing.GroupLayout.DEFAULT_SIZE, 145, Short.MAX_VALUE)
                .addContainerGap())
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlHorasValorLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(lblTempoTotalValor, javax.swing.GroupLayout.PREFERRED_SIZE, 78, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(41, 41, 41))
        );
        pnlHorasValorLayout.setVerticalGroup(
            pnlHorasValorLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHorasValorLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblCT)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblTempoTotalValor)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pnlGanhoHora.setBackground(new java.awt.Color(255, 102, 0));

        lblGG.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblGG.setForeground(new java.awt.Color(255, 255, 255));
        lblGG.setText("Ganho Médio por Hora");

        lblMediaGanhoHora.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblMediaGanhoHora.setForeground(new java.awt.Color(255, 255, 255));
        lblMediaGanhoHora.setText("R$ 0,00 / h");

        javax.swing.GroupLayout pnlGanhoHoraLayout = new javax.swing.GroupLayout(pnlGanhoHora);
        pnlGanhoHora.setLayout(pnlGanhoHoraLayout);
        pnlGanhoHoraLayout.setHorizontalGroup(
            pnlGanhoHoraLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlGanhoHoraLayout.createSequentialGroup()
                .addGroup(pnlGanhoHoraLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlGanhoHoraLayout.createSequentialGroup()
                        .addGap(16, 16, 16)
                        .addComponent(lblGG))
                    .addGroup(pnlGanhoHoraLayout.createSequentialGroup()
                        .addGap(30, 30, 30)
                        .addComponent(lblMediaGanhoHora, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(18, Short.MAX_VALUE))
        );
        pnlGanhoHoraLayout.setVerticalGroup(
            pnlGanhoHoraLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlGanhoHoraLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblGG)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblMediaGanhoHora)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        tblValorTarefas.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null}
            },
            new String [] {
                "Topico", "Tarefa", "Valor Total (R$)", "Ciclos", "Tempo Registrado", "Ganho / Hora (R$/h)"
            }
        ));
        jScrollPane1.setViewportView(tblValorTarefas);

        pnlGraficoValor.setBackground(new java.awt.Color(255, 255, 255));
        pnlGraficoValor.setLayout(new javax.swing.BoxLayout(pnlGraficoValor, javax.swing.BoxLayout.Y_AXIS));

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
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(100, 100, 100)
                        .addComponent(pnlGraficoValor, javax.swing.GroupLayout.PREFERRED_SIZE, 676, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addGap(205, 205, 205)
                        .addComponent(btnRelatorio)
                        .addGap(28, 28, 28)
                        .addComponent(btnVoltar, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
            .addGroup(layout.createSequentialGroup()
                .addGap(19, 19, 19)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(lblTituloValor)
                        .addGap(229, 229, 229))
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(lblMensagem)
                                .addGroup(layout.createSequentialGroup()
                                    .addGap(6, 6, 6)
                                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 828, javax.swing.GroupLayout.PREFERRED_SIZE)))
                            .addGroup(layout.createSequentialGroup()
                                .addGap(27, 27, 27)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(cbEscopoValor, javax.swing.GroupLayout.PREFERRED_SIZE, 186, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(lblST))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(pnlValorTotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(pnlHorasValor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(pnlGanhoHora, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                        .addGap(0, 50, Short.MAX_VALUE))))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblTituloValor)
                        .addGap(26, 26, 26)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(pnlValorTotal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(pnlHorasValor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(pnlGanhoHora, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblST)
                        .addGap(18, 18, 18)
                        .addComponent(cbEscopoValor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(29, 29, 29)))
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 143, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(pnlGraficoValor, javax.swing.GroupLayout.PREFERRED_SIZE, 222, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 47, Short.MAX_VALUE)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnVoltar)
                    .addComponent(btnRelatorio))
                .addGap(26, 26, 26)
                .addComponent(lblMensagem)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cbEscopoValorActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cbEscopoValorActionPerformed
        // TODO add your handling code here:
        atualizarIndicadorValor();
    }//GEN-LAST:event_cbEscopoValorActionPerformed

    private void btnVoltarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnVoltarActionPerformed
        // TODO add your handling code here:
        dispose();
    }//GEN-LAST:event_btnVoltarActionPerformed

    private void btnRelatorioActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRelatorioActionPerformed
        // TODO add your handling code here:
        gerarRelatorioValor();
    }//GEN-LAST:event_btnRelatorioActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnRelatorio;
    private javax.swing.JButton btnVoltar;
    private javax.swing.JComboBox<String> cbEscopoValor;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblCT;
    private javax.swing.JLabel lblGG;
    private javax.swing.JLabel lblMediaGanhoHora;
    private javax.swing.JLabel lblMensagem;
    private javax.swing.JLabel lblPR;
    private javax.swing.JLabel lblST;
    private javax.swing.JLabel lblTempoTotalValor;
    private javax.swing.JLabel lblTituloValor;
    private javax.swing.JLabel lblValorTotalGeral;
    private javax.swing.JPanel pnlGanhoHora;
    private javax.swing.JPanel pnlGraficoValor;
    private javax.swing.JPanel pnlHorasValor;
    private javax.swing.JPanel pnlValorTotal;
    private javax.swing.JTable tblValorTarefas;
    // End of variables declaration//GEN-END:variables
}
