
package Telas;

import AcessoDB.ModuloDbConecta;
import Modelos.GeradorRelatorio;
import Modelos.SessaoUsuario;
import java.awt.Color;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableModel;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TelaIndTarefaAcomp extends javax.swing.JInternalFrame {

    private final TelaTarefa telaPrincipal;
    private boolean carregandoInicial = false;
    
    // Classe auxiliar para armazenar cada registro individualmente
    private static class RegistroExecucao {
        LocalDateTime dataHora;
        long segundos;

        RegistroExecucao(LocalDateTime dataHora, long segundos) {
            this.dataHora = dataHora;
            this.segundos = segundos;
        }
    }
    
    public void exibirTutorialTela() {
        String textoTutorial = "<html>"
                + "<body style='width: 390px; font-family: Segoe UI, sans-serif;'>"
                + "<h2 style='color: #0033FF; margin-bottom: 5px;'>Guia - Monitoramento Diário</h2>"
                + "<p>Acompanhe a regularidade das suas atividades diárias (como sono, estudo ou exercícios):</p>"
                + "<hr>"
                + "<ol>"
                + "<li><b>Escolher Tarefa:</b> Selecione no menu superior qual tarefa deseja monitorar diariamente.</li>"
                + "<li><b>Definir Meta (Alvo, Mín e Máx):</b> Informe em horas qual é o seu objetivo diário (ex: <b>8.0</b>), o mínimo aceitável (<b>7.0</b>) e o máximo (<b>9.0</b>).</li>"
                + "<li><b>Salvar Configuração:</b> Clique em <b>Monitorar</b>. Sua escolha fica gravada mesmo que você feche o sistema e entre novamente.</li>"
                + "<li><b>Médias Semanal e Mensal:</b> Os cards exibem sua média diária nos últimos 7 e 30 dias, ficando <b>verdes</b> dentro da faixa ou <b>vermelhos</b> fora dela.</li>"
                + "</ol>"
                + "</body>"
                + "</html>";

        JOptionPane.showMessageDialog(this, textoTutorial, "Tutorial - Monitoramento Diário", JOptionPane.INFORMATION_MESSAGE);
    }
    
    public void atualizarIndicadorAcomp() {
        DefaultTableModel modelo = (DefaultTableModel) tblAcompanhamento.getModel();
        modelo.setRowCount(0);

        Object selecionado = cbTarefaMonitorada.getSelectedItem();
        if (!(selecionado instanceof ItemTarefaCombo)) {
            lblValorMeta.setText("Sem tarefa");
            lblMediaSemanal.setText("0h 00m / reg");
            lblMediaMensal.setText("0h 00m / reg");
            return;
        }

        ItemTarefaCombo tarefa = (ItemTarefaCombo) selecionado;

        int idUsuario = SessaoUsuario.getInstance().getIdUsuario();
        double[] configSalva = Modelos.GerenciadorLocal.carregarConfiguracaoMonitoramento(idUsuario);
        if (configSalva != null && (int) Math.round(configSalva[0]) == tarefa.id
                && txtMetaAlvo.getText().trim().isEmpty()) {
            txtMetaAlvo.setText(String.valueOf(configSalva[1]));
            txtMetaMin.setText(String.valueOf(configSalva[2]));
            txtMetaMax.setText(String.valueOf(configSalva[3]));
        }

        double alvo = 0, min = 0, max = 0;
        boolean temMeta = false;
        try {
            if (!txtMetaAlvo.getText().trim().isEmpty()
                    && !txtMetaMin.getText().trim().isEmpty()
                    && !txtMetaMax.getText().trim().isEmpty()) {
                alvo = Double.parseDouble(txtMetaAlvo.getText().trim().replace(",", "."));
                min = Double.parseDouble(txtMetaMin.getText().trim().replace(",", "."));
                max = Double.parseDouble(txtMetaMax.getText().trim().replace(",", "."));
                if (alvo > 0 && min >= 0 && max >= min && alvo >= min && alvo <= max) {
                    temMeta = true;
                }
            }
        } catch (NumberFormatException ignored) {
            temMeta = false;
        }

        if (temMeta) {
            lblValorMeta.setText(String.format("%.1fh (%.1f-%.1f)", alvo, min, max));
        } else {
            lblValorMeta.setText("Sem meta");
        }

        // 1. Busca cada registro finalizado separadamente (sem GROUP BY para não somar)
        String sqlRegistros = "SELECT a.dt_registro_acao AS dt_fim, "
                + "COALESCE(TIMESTAMPDIFF(SECOND, ("
                + "  SELECT a2.dt_registro_acao FROM t_acao a2 "
                + "  WHERE a2.id_tarefa = a.id_tarefa AND a2.tp_acao = 'Iniciada' AND a2.dt_registro_acao < a.dt_registro_acao "
                + "  ORDER BY a2.dt_registro_acao DESC LIMIT 1"
                + "), a.dt_registro_acao), 0) AS seg_execucao "
                + "FROM t_acao a "
                + "WHERE a.id_tarefa = ? AND a.tp_acao = 'Finalizada' "
                + "ORDER BY a.dt_registro_acao ASC"; // Ordem cronológica para contar os blocos de 7 e 30

        List<RegistroExecucao> registros = new ArrayList<>();

        try (PreparedStatement pst = obterConexao().prepareStatement(sqlRegistros)) {
            pst.setInt(1, tarefa.id);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("dt_fim");
                    long segs = Math.max(0, rs.getLong("seg_execucao"));
                    if (ts != null) {
                        registros.add(new RegistroExecucao(ts.toLocalDateTime(), segs));
                    }
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erro ao consultar ações finalizadas: " + e.getMessage());
        }

        // 2. Cálculo das médias em blocos de 7 (semanal) e 30 (mensal)
        double mediaHorasSemanal = calcularMediaPorBloco(registros, 7);
        double mediaHorasMensal = calcularMediaPorBloco(registros, 30);

        lblMediaSemanal.setText(formatarHorasMinutos(mediaHorasSemanal));
        lblMediaMensal.setText(formatarHorasMinutos(mediaHorasMensal));

        aplicarCorCardMeta(pnlCardMediaSemanal, mediaHorasSemanal, temMeta, min, max, new Color(255, 102, 0));
        aplicarCorCardMeta(pnlCardMediaMensal, mediaHorasMensal, temMeta, min, max, new Color(0, 51, 255));

        // 3. Preenche a tabela do mais recente para o mais antigo (registros separados)
        List<RegistroExecucao> registrosExibicao = new ArrayList<>(registros);
        Collections.reverse(registrosExibicao);

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        for (RegistroExecucao reg : registrosExibicao) {
            double horasReg = reg.segundos / 3600.0;
            String status = "Sem meta informada";
            if (temMeta) {
                if (horasReg < min) {
                    status = "Não Atende (Abaixo do Mínimo)";
                } else if (horasReg > max) {
                    status = "Não Atende (Acima do Máximo)";
                } else {
                    status = "Atende (Dentro da Meta)";
                }
            }
            modelo.addRow(new Object[]{
                reg.dataHora.format(fmt),
                formatarHorasMinutos(horasReg),
                temMeta ? String.format("%.1fh", alvo) : "-",
                temMeta ? String.format("%.1fh - %.1fh", min, max) : "-",
                status
            });
        }
    }

    /**
     * Soma o tempo total e divide pela quantidade de registros do ciclo atual.
     * Ex (tamanhoBloco = 7):
     * - 1 a 7 registros: soma todos e divide por 1..7.
     * - 8 registros: inicia novo ciclo com o 8º registro (divide por 1).
     * - 14 registros: soma do 8º ao 14º e divide por 7.
     */
    private double calcularMediaPorBloco(List<RegistroExecucao> registros, int tamanhoBloco) {
        int totalRegistros = registros.size();
        if (totalRegistros == 0) {
            return 0.0;
        }

        int resto = totalRegistros % tamanhoBloco;
        int qtdNoBlocoAtual = (resto == 0) ? tamanhoBloco : resto;
        int indiceInicio = totalRegistros - qtdNoBlocoAtual;

        long somaSegundos = 0;
        for (int i = indiceInicio; i < totalRegistros; i++) {
            somaSegundos += registros.get(i).segundos;
        }

        return (somaSegundos / 3600.0) / qtdNoBlocoAtual;
    }
    
    private static class ItemTarefaCombo {

        int id;
        String nome;
        String topico;

        ItemTarefaCombo(int id, String nome, String topico) {
            this.id = id;
            this.nome = nome;
            this.topico = topico;
        }

        @Override
        public String toString() {
            return nome + " (" + topico + ")";
        }
    }

    private Connection obterConexao() {
        if (telaPrincipal != null) {
            return telaPrincipal.getConexao();
        }
        return ModuloDbConecta.connector();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void carregarComboTarefas() {
        carregandoInicial = true;
        int idUsuario = SessaoUsuario.getInstance().getIdUsuario();
        DefaultComboBoxModel model = new DefaultComboBoxModel();
        String sql = "SELECT t.id_tarefa, t.nm_tarefa, tp.nm_topico "
                + "FROM t_tarefa t INNER JOIN t_topico tp ON t.id_topico = tp.id_topico "
                + "WHERE t.id_usuario = ? ORDER BY t.nm_tarefa ASC";
        try (PreparedStatement pst = obterConexao().prepareStatement(sql)) {
            pst.setInt(1, idUsuario);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    model.addElement(new ItemTarefaCombo(
                            rs.getInt("id_tarefa"),
                            rs.getString("nm_tarefa"),
                            rs.getString("nm_topico")
                    ));
                }
            }
            cbTarefaMonitorada.setModel(model);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erro ao carregar tarefas: " + e.getMessage());
        } finally {
            carregandoInicial = false;
        }
    }

    private void restaurarMonitoramentoSalvo() {
        int idUsuario = SessaoUsuario.getInstance().getIdUsuario();
        double[] config = Modelos.GerenciadorLocal.carregarConfiguracaoMonitoramento(idUsuario);
        if (config == null) {
            return;
        }

        int idTarefaSalva = (int) Math.round(config[0]);
        double alvo = config[1];
        double min = config[2];
        double max = config[3];

        carregandoInicial = true;
        try {
            for (int i = 0; i < cbTarefaMonitorada.getItemCount(); i++) {
                Object item = cbTarefaMonitorada.getItemAt(i);
                if (item instanceof ItemTarefaCombo && ((ItemTarefaCombo) item).id == idTarefaSalva) {
                    cbTarefaMonitorada.setSelectedIndex(i);
                    txtMetaAlvo.setText(String.valueOf(alvo));
                    txtMetaMin.setText(String.valueOf(min));
                    txtMetaMax.setText(String.valueOf(max));
                    break;
                }
            }
        } finally {
            carregandoInicial = false;
        }
    }

    private void salvarECalcularMonitoramento() {
        Object selecionado = cbTarefaMonitorada.getSelectedItem();
        if (!(selecionado instanceof ItemTarefaCombo)) {
            JOptionPane.showMessageDialog(this, "Selecione uma tarefa para monitorar.");
            return;
        }

        String alvoStr = txtMetaAlvo.getText().trim();
        String minStr = txtMetaMin.getText().trim();
        String maxStr = txtMetaMax.getText().trim();

        if (alvoStr.isEmpty() || minStr.isEmpty() || maxStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Preencha os campos Meta Alvo, Mínimo e Máximo em horas (ex: 8, 7 e 9).");
            return;
        }

        try {
            double alvo = Double.parseDouble(alvoStr.replace(",", "."));
            double min = Double.parseDouble(minStr.replace(",", "."));
            double max = Double.parseDouble(maxStr.replace(",", "."));

            if (min < 0 || alvo <= 0 || max < min || alvo < min || alvo > max) {
                JOptionPane.showMessageDialog(this, "Verifique os valores: Mínimo <= Meta Alvo <= Máximo (e maiores que zero).");
                return;
            }

            ItemTarefaCombo tarefa = (ItemTarefaCombo) selecionado;
            int idUsuario = SessaoUsuario.getInstance().getIdUsuario();

            Modelos.GerenciadorLocal.salvarConfiguracaoMonitoramento(idUsuario, tarefa.id, alvo, min, max);
            atualizarIndicadorAcomp();
            JOptionPane.showMessageDialog(this, "Monitoramento salvo! Mesmo ao logar novamente, '" + tarefa.nome + "' continuará selecionada.");

        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Digite apenas números válidos para as horas (ex: 8.0 ou 7,5).");
        }
    }

    private void limparMonitoramentoSalvo() {
        int idUsuario = SessaoUsuario.getInstance().getIdUsuario();
        Modelos.GerenciadorLocal.removerConfiguracaoMonitoramento(idUsuario);
        txtMetaAlvo.setText("");
        txtMetaMin.setText("");
        txtMetaMax.setText("");
        atualizarIndicadorAcomp();
        JOptionPane.showMessageDialog(this, "Configuração de monitoramento removida.");
    }


    private void aplicarCorCardMeta(javax.swing.JPanel painel, double mediaHoras, boolean temMeta, double min, double max, Color corPadrao) {
        if (!temMeta) {
            painel.setBackground(corPadrao);
        } else if (mediaHoras >= min && mediaHoras <= max) {
            painel.setBackground(new Color(0, 153, 0));
        } else {
            painel.setBackground(new Color(204, 0, 0));
        }
    }

    private String formatarHorasMinutos(double horasDecimais) {
        int totalMin = (int) Math.round(horasDecimais * 60);
        int h = totalMin / 60;
        int m = totalMin % 60;
        return String.format("%dh %02dm", h, m);
    }

    private void gerarRelatorioAcomp() {
        Map<String, String> resumo = new LinkedHashMap<>();
        Object sel = cbTarefaMonitorada.getSelectedItem();
        resumo.put("Tarefa Monitorada", sel != null ? sel.toString() : "Nenhuma");
        resumo.put("Meta Diária Definida", lblValorMeta.getText());
        resumo.put("Média Semanal (7d)", lblMediaSemanal.getText());
        resumo.put("Média Mensal (30d)", lblMediaMensal.getText());
        GeradorRelatorio.exportarRelatorio(this, "Monitoramento Diário de Tarefas", resumo, tblAcompanhamento);
    }
    
    public TelaIndTarefaAcomp(TelaTarefa telaPrincipal) {
        initComponents();
        this.telaPrincipal = telaPrincipal;
        lblMensagem.setText("Dica: Escolha a tarefa, defina a meta diária (Alvo, Mín e Máx) e clique em 'Monitorar'.");

        // Conecta o botão Monitorar (btnSalvarMeta)
        btnSalvarMeta.addActionListener(evt -> salvarECalcularMonitoramento());

        carregarComboTarefas();
        restaurarMonitoramentoSalvo();
        atualizarIndicadorAcomp();
    }


    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTituloTela = new javax.swing.JLabel();
        lblST = new javax.swing.JLabel();
        cbTarefaMonitorada = new javax.swing.JComboBox<>();
        lblMD = new javax.swing.JLabel();
        txtMetaAlvo = new javax.swing.JTextField();
        lblMD1 = new javax.swing.JLabel();
        txtMetaMin = new javax.swing.JTextField();
        lblMD2 = new javax.swing.JLabel();
        txtMetaMax = new javax.swing.JTextField();
        btnSalvarMeta = new javax.swing.JButton();
        btnExcluirMeta = new javax.swing.JButton();
        pnlCardMeta = new javax.swing.JPanel();
        lblM = new javax.swing.JLabel();
        lblValorMeta = new javax.swing.JLabel();
        pnlCardMediaMensal = new javax.swing.JPanel();
        lbl30 = new javax.swing.JLabel();
        lblMediaMensal = new javax.swing.JLabel();
        pnlCardMediaSemanal = new javax.swing.JPanel();
        lbl9 = new javax.swing.JLabel();
        lblMediaSemanal = new javax.swing.JLabel();
        btnVoltar = new javax.swing.JButton();
        lblMensagem = new javax.swing.JLabel();
        jLabel1 = new javax.swing.JLabel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        tblAcompanhamento = new javax.swing.JTable();
        btnRelatorio = new javax.swing.JButton();

        setResizable(true);
        setTitle("Indicador - Monitoramento Diário");

        lblTituloTela.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblTituloTela.setForeground(new java.awt.Color(0, 51, 255));
        lblTituloTela.setText("Monitoramento Diário de Tarefas");

        lblST.setText("Selecionar Tarefa:");

        cbTarefaMonitorada.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Minhas Tarefas" }));
        cbTarefaMonitorada.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cbTarefaMonitoradaActionPerformed(evt);
            }
        });

        lblMD.setText("Meta Diária (h):");

        lblMD1.setText("Mínimo (h):");

        lblMD2.setText("Máximo (h):");

        btnSalvarMeta.setBackground(new java.awt.Color(0, 51, 255));
        btnSalvarMeta.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnSalvarMeta.setForeground(new java.awt.Color(255, 255, 255));
        btnSalvarMeta.setText("Monitorar");

        btnExcluirMeta.setBackground(new java.awt.Color(255, 102, 102));
        btnExcluirMeta.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnExcluirMeta.setForeground(new java.awt.Color(255, 255, 255));
        btnExcluirMeta.setText("Remover Tarefa");
        btnExcluirMeta.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnExcluirMetaActionPerformed(evt);
            }
        });

        pnlCardMeta.setBackground(new java.awt.Color(0, 51, 255));

        lblM.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblM.setForeground(new java.awt.Color(255, 255, 255));
        lblM.setText("Meta Diária Definida");

        lblValorMeta.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblValorMeta.setForeground(new java.awt.Color(255, 255, 255));
        lblValorMeta.setText("8,0h");

        javax.swing.GroupLayout pnlCardMetaLayout = new javax.swing.GroupLayout(pnlCardMeta);
        pnlCardMeta.setLayout(pnlCardMetaLayout);
        pnlCardMetaLayout.setHorizontalGroup(
            pnlCardMetaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCardMetaLayout.createSequentialGroup()
                .addContainerGap(37, Short.MAX_VALUE)
                .addGroup(pnlCardMetaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlCardMetaLayout.createSequentialGroup()
                        .addComponent(lblM)
                        .addGap(29, 29, 29))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlCardMetaLayout.createSequentialGroup()
                        .addComponent(lblValorMeta, javax.swing.GroupLayout.PREFERRED_SIZE, 62, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(46, 46, 46))))
        );
        pnlCardMetaLayout.setVerticalGroup(
            pnlCardMetaLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCardMetaLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblM)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblValorMeta)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pnlCardMediaMensal.setBackground(new java.awt.Color(0, 51, 255));

        lbl30.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lbl30.setForeground(new java.awt.Color(255, 255, 255));
        lbl30.setText("Média Mensal");

        lblMediaMensal.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblMediaMensal.setForeground(new java.awt.Color(255, 255, 255));
        lblMediaMensal.setText("0h 00m / dia");

        javax.swing.GroupLayout pnlCardMediaMensalLayout = new javax.swing.GroupLayout(pnlCardMediaMensal);
        pnlCardMediaMensal.setLayout(pnlCardMediaMensalLayout);
        pnlCardMediaMensalLayout.setHorizontalGroup(
            pnlCardMediaMensalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCardMediaMensalLayout.createSequentialGroup()
                .addGap(42, 42, 42)
                .addComponent(lbl30)
                .addContainerGap(54, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlCardMediaMensalLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(lblMediaMensal, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(23, 23, 23))
        );
        pnlCardMediaMensalLayout.setVerticalGroup(
            pnlCardMediaMensalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCardMediaMensalLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lbl30)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblMediaMensal)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pnlCardMediaSemanal.setBackground(new java.awt.Color(255, 102, 0));

        lbl9.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lbl9.setForeground(new java.awt.Color(255, 255, 255));
        lbl9.setText("Média Semanal");

        lblMediaSemanal.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblMediaSemanal.setForeground(new java.awt.Color(255, 255, 255));
        lblMediaSemanal.setText("0h 00m / dia");

        javax.swing.GroupLayout pnlCardMediaSemanalLayout = new javax.swing.GroupLayout(pnlCardMediaSemanal);
        pnlCardMediaSemanal.setLayout(pnlCardMediaSemanalLayout);
        pnlCardMediaSemanalLayout.setHorizontalGroup(
            pnlCardMediaSemanalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCardMediaSemanalLayout.createSequentialGroup()
                .addGap(42, 42, 42)
                .addComponent(lbl9)
                .addContainerGap(46, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, pnlCardMediaSemanalLayout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(lblMediaSemanal, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(21, 21, 21))
        );
        pnlCardMediaSemanalLayout.setVerticalGroup(
            pnlCardMediaSemanalLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCardMediaSemanalLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lbl9)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(lblMediaSemanal)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        btnVoltar.setBackground(new java.awt.Color(255, 255, 204));
        btnVoltar.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        btnVoltar.setText("Voltar");
        btnVoltar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnVoltarActionPerformed(evt);
            }
        });

        lblMensagem.setText("Mensagem...");

        jLabel1.setText("ex: 8.0");

        jLabel2.setText("ex: 7.0");

        jLabel3.setText("ex: 9.0");

        tblAcompanhamento.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null},
                {null, null, null, null, null}
            },
            new String [] {
                "Data", "Tempo Executado", "Meta Alvo", "Faixa (Min - Max)", "Status"
            }
        ));
        jScrollPane1.setViewportView(tblAcompanhamento);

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
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addComponent(lblTituloTela)
                        .addGap(286, 286, 286))
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addComponent(pnlCardMeta, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(52, 52, 52)
                        .addComponent(pnlCardMediaSemanal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(55, 55, 55)
                        .addComponent(pnlCardMediaMensal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(116, 116, 116))))
            .addGroup(layout.createSequentialGroup()
                .addGap(65, 65, 65)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addGap(74, 74, 74)
                                .addComponent(btnSalvarMeta)
                                .addGap(18, 18, 18)
                                .addComponent(btnExcluirMeta))
                            .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                .addGroup(layout.createSequentialGroup()
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                        .addComponent(lblMD)
                                        .addComponent(lblST))
                                    .addGap(27, 27, 27)
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                                        .addComponent(cbTarefaMonitorada, javax.swing.GroupLayout.PREFERRED_SIZE, 224, javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addGroup(layout.createSequentialGroup()
                                            .addComponent(txtMetaAlvo, javax.swing.GroupLayout.PREFERRED_SIZE, 166, javax.swing.GroupLayout.PREFERRED_SIZE)
                                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                            .addComponent(jLabel1))))
                                .addGroup(layout.createSequentialGroup()
                                    .addComponent(lblMD2)
                                    .addGap(27, 27, 27)
                                    .addComponent(txtMetaMax, javax.swing.GroupLayout.PREFERRED_SIZE, 166, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGap(21, 21, 21)
                                    .addComponent(jLabel3))
                                .addGroup(layout.createSequentialGroup()
                                    .addComponent(lblMD1)
                                    .addGap(27, 27, 27)
                                    .addComponent(txtMetaMin, javax.swing.GroupLayout.PREFERRED_SIZE, 166, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGap(23, 23, 23)
                                    .addComponent(jLabel2))))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 26, Short.MAX_VALUE)
                        .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 463, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap())
                    .addGroup(layout.createSequentialGroup()
                        .addGap(135, 135, 135)
                        .addComponent(btnRelatorio, javax.swing.GroupLayout.PREFERRED_SIZE, 144, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(31, 31, 31)
                        .addComponent(btnVoltar, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblMensagem)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(32, 32, 32)
                .addComponent(lblTituloTela)
                .addGap(30, 30, 30)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(pnlCardMediaMensal, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                        .addComponent(pnlCardMediaSemanal, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(pnlCardMeta, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(68, 68, 68)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(lblST)
                            .addComponent(cbTarefaMonitorada, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(18, 18, 18)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(lblMD)
                            .addComponent(txtMetaAlvo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel1))
                        .addGap(18, 18, 18)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(lblMD1)
                            .addComponent(txtMetaMin, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel2))
                        .addGap(18, 18, 18)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(lblMD2)
                            .addComponent(txtMetaMax, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel3))
                        .addGap(32, 32, 32)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(btnSalvarMeta)
                            .addComponent(btnExcluirMeta)))
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 208, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(52, 52, 52)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnVoltar)
                    .addComponent(btnRelatorio))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 89, Short.MAX_VALUE)
                .addComponent(lblMensagem)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cbTarefaMonitoradaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cbTarefaMonitoradaActionPerformed
        // TODO add your handling code here:
        if (!carregandoInicial) {
            atualizarIndicadorAcomp();
        }
    }//GEN-LAST:event_cbTarefaMonitoradaActionPerformed

    private void btnExcluirMetaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnExcluirMetaActionPerformed
        // TODO add your handling code here:
        limparMonitoramentoSalvo();
    }//GEN-LAST:event_btnExcluirMetaActionPerformed

    private void btnVoltarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnVoltarActionPerformed
        // TODO add your handling code here:
        dispose();
    }//GEN-LAST:event_btnVoltarActionPerformed

    private void btnRelatorioActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRelatorioActionPerformed
        // TODO add your handling code here:
        gerarRelatorioAcomp();
    }//GEN-LAST:event_btnRelatorioActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnExcluirMeta;
    private javax.swing.JButton btnRelatorio;
    private javax.swing.JButton btnSalvarMeta;
    private javax.swing.JButton btnVoltar;
    private javax.swing.JComboBox<String> cbTarefaMonitorada;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lbl30;
    private javax.swing.JLabel lbl9;
    private javax.swing.JLabel lblM;
    private javax.swing.JLabel lblMD;
    private javax.swing.JLabel lblMD1;
    private javax.swing.JLabel lblMD2;
    private javax.swing.JLabel lblMediaMensal;
    private javax.swing.JLabel lblMediaSemanal;
    private javax.swing.JLabel lblMensagem;
    private javax.swing.JLabel lblST;
    private javax.swing.JLabel lblTituloTela;
    private javax.swing.JLabel lblValorMeta;
    private javax.swing.JPanel pnlCardMediaMensal;
    private javax.swing.JPanel pnlCardMediaSemanal;
    private javax.swing.JPanel pnlCardMeta;
    private javax.swing.JTable tblAcompanhamento;
    private javax.swing.JTextField txtMetaAlvo;
    private javax.swing.JTextField txtMetaMax;
    private javax.swing.JTextField txtMetaMin;
    // End of variables declaration//GEN-END:variables
}
