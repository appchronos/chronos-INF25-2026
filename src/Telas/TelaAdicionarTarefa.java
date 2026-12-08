
package Telas;

import Modelos.ConfigGemini;
import Modelos.SessaoUsuario;
import javax.swing.JOptionPane;
import java.sql.*;
import AcessoDB.ModuloDbConecta;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import javax.swing.SwingWorker;

public class TelaAdicionarTarefa extends javax.swing.JInternalFrame {
    
    private TelaTarefa telaPrincipal;
    private Connection conexao = null;
    private static final int LIMITE_MAX_DESCRICAO = 30;
    
    private String limitarTextoCurto(String texto, int maxChars) {
        if (texto == null) {
            return "";
        }
        String limpo = texto.replaceAll("\\s+", " ").trim();
        if (limpo.length() <= maxChars) {
            return limpo;
        }
        String cortado = limpo.substring(0, maxChars);
        int ultimoEspaco = cortado.lastIndexOf(' ');
        if (ultimoEspaco > 10) {
            cortado = cortado.substring(0, ultimoEspaco);
        }
        return cortado.trim();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void preencherComboTopicos() {
        String sql = "SELECT id_topico, nm_topico FROM t_topico ORDER BY id_topico ASC";

        cbTopico.setModel(new javax.swing.DefaultComboBoxModel<>());

        try (PreparedStatement pstLocal = conexao.prepareStatement(sql); ResultSet rsLocal = pstLocal.executeQuery()) {

            cbTopico.removeAllItems();

            while (rsLocal.next()) {
                Modelos.Topico topico = new Modelos.Topico(rsLocal.getInt("id_topico"), rsLocal.getString("nm_topico"));
                ((javax.swing.DefaultComboBoxModel) cbTopico.getModel()).addElement(topico);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Erro ao carregar tópicos: " + e.getMessage());
        }
    }

    private void solicitarSugestaoIA() {
        String nomeAtual = txtNome.getText().trim();
        String descAtual = txtDescricao.getText().trim();

        // Valida se o usuário escreveu o nome da tarefa antes de pedir sugestão à IA
        if (nomeAtual.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Primeiro escreva o nome da sua tarefa para que a IA possa sugerir uma descrição e o tópico ideal!",
                    "Atenção - Nome da Tarefa",
                    JOptionPane.WARNING_MESSAGE
            );
            txtNome.requestFocus();
            return;
        }

        int idUsuario = SessaoUsuario.getInstance().getIdUsuario();

        btnSugestaoIA.setEnabled(false);
        btnSugestaoIA.setText("Consultando IA...");

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                StringBuilder historicoUsuario = new StringBuilder();
                String sql = "SELECT tp.nm_topico, t.nm_tarefa FROM t_tarefa t "
                        + "INNER JOIN t_topico tp ON t.id_topico = tp.id_topico "
                        + "WHERE t.id_usuario = ? ORDER BY t.id_tarefa DESC LIMIT 10";

                try (PreparedStatement pst = conexao.prepareStatement(sql)) {
                    pst.setInt(1, idUsuario);
                    try (ResultSet rs = pst.executeQuery()) {
                        while (rs.next()) {
                            historicoUsuario.append("- [")
                                    .append(rs.getString("nm_topico"))
                                    .append("] ")
                                    .append(rs.getString("nm_tarefa"))
                                    .append("\n");
                        }
                    }
                }

                String prompt = "Você é o assistente de cadastro do aplicativo de tarefas Chronos.\n"
                        + "Tópicos válidos disponíveis (USE EXATAMENTE UM DESTES NOMES): "
                        + "Estudo, Casa, Projeto, Rotina, Trabalho, Viagem, Livro, Pesquisa, Outro.\n\n"
                        + "Dados atuais digitados pelo usuário:\n"
                        + "- Nome digitado: " + nomeAtual + "\n"
                        + "- Descrição digitada: " + (descAtual.isEmpty() ? "(vazia)" : descAtual) + "\n\n"
                        + "Últimas tarefas deste usuário (ID " + idUsuario + "):\n"
                        + (historicoUsuario.length() == 0 ? "(nenhuma tarefa anterior)" : historicoUsuario.toString()) + "\n\n"
                        + "Instruções:\n"
                        + "1. Refine o nome da tarefa para ficar claro, objetivo e acionável.\n"
                        + "2. Crie uma descrição ULTRACURTA e direta de NO MÁXIMO 30 CARACTERES (apenas poucas palavras-chave, sem ponto final, pois o campo visual não comporta textos maiores).\n"
                        + "3. Escolha o tópico exato mais adequado entre os 9 disponíveis.\n"
                        + "4. Avalie se para este tipo de tarefa faz sentido o usuário programar uma Data/Hora Limite de Finalização e/ou atribuir um Valor/Peso. Escreva uma recomendação amigável em 1 frase curta orientando-o (ou escreva NENHUMA se não for necessário).\n"
                        + "5. Responda ESTRITAMENTE neste formato de 5 linhas (sem markdown, sem asteriscos):\n"
                        + "NOME: <nome curto da tarefa>\n"
                        + "DESCRICAO: <descrição curtíssima com no máximo 30 caracteres>\n"
                        + "TOPICO: <um dos 9 tópicos exatos>\n"
                        + "MOTIVO: <explicação curta em 1 frase>\n"
                        + "DICA_EXTRA: <orientação sobre programar prazo e/ou colocar valor na tarefa, ou NENHUMA>";

                return ConfigGemini.consultarGemini(prompt);
            }

            @Override
            protected void done() {
                btnSugestaoIA.setEnabled(true);
                btnSugestaoIA.setText("Sugestão IA");

                try {
                    String resposta = get();
                    String nomeSugerido = "";
                    String descricaoSugerida = "";
                    String topicoSugerido = "";
                    String motivo = "";
                    String dicaExtra = "";

                    for (String linha : resposta.split("\n")) {
                        String l = linha.trim();
                        String upper = l.toUpperCase();
                        if (upper.startsWith("NOME:")) {
                            nomeSugerido = l.substring(l.indexOf(':') + 1).trim();
                        } else if (upper.startsWith("DESCRICAO:") || upper.startsWith("DESCRIÇÃO:")) {
                            descricaoSugerida = l.substring(l.indexOf(':') + 1).trim();
                        } else if (upper.startsWith("TOPICO:") || upper.startsWith("TÓPICO:")) {
                            topicoSugerido = l.substring(l.indexOf(':') + 1).trim();
                        } else if (upper.startsWith("MOTIVO:")) {
                            motivo = l.substring(l.indexOf(':') + 1).trim();
                        } else if (upper.startsWith("DICA_EXTRA:")) {
                            dicaExtra = l.substring(l.indexOf(':') + 1).trim();
                        }
                    }

                    if (nomeSugerido.isEmpty() || topicoSugerido.isEmpty()) {
                        JOptionPane.showMessageDialog(TelaAdicionarTarefa.this,
                                "Não foi possível interpretar a sugestão da IA:\n" + resposta,
                                "Sugestão IA", JOptionPane.WARNING_MESSAGE);
                        return;
                    }

                    boolean temDicaExtra = !dicaExtra.isEmpty()
                            && !dicaExtra.equalsIgnoreCase("NENHUMA")
                            && !dicaExtra.equalsIgnoreCase("NENHUM");

                    String blocoDicaExtra = temDicaExtra
                            ? "<div style='background-color: #FFF8E7; border-left: 3px solid #FF9900; padding: 6px 8px; margin-top: 8px;'>"
                            + "<b>Dica de Planejamento:</b> " + dicaExtra + "</div>"
                            : "";

                    String mensagemHtml = "<html><body style='width: 370px; font-family: Segoe UI, sans-serif;'>"
                            + "<h3 style='color: #0033FF; margin-top: 0;'>Sugestão da IA Gemini</h3>"
                            + "<p><b>Nome da Tarefa:</b> " + nomeSugerido + "</p>"
                            + "<p><b>Descrição Sugerida:</b> " + (descricaoSugerida.isEmpty() ? "(sem descrição)" : descricaoSugerida) + "</p>"
                            + "<p><b>Tópico Recomendado:</b> " + topicoSugerido + "</p>"
                            + (motivo.isEmpty() ? "" : "<p><i>" + motivo + "</i></p>")
                            + blocoDicaExtra
                            + "<hr><p>Deseja aplicar o nome, descrição e tópico sugeridos?</p>"
                            + "</body></html>";

                    Object[] opcoes = {"Aceitar Sugestão", "Recusar"};
                    int escolha = JOptionPane.showOptionDialog(
                            TelaAdicionarTarefa.this,
                            mensagemHtml,
                            "Sugestão Inteligente - Chronos",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.QUESTION_MESSAGE,
                            null,
                            opcoes,
                            opcoes[0]
                    );

                    // Preenche apenas Nome, Descrição e Tópico; Valor e Data/Hora permanecem intocados
                    if (escolha == JOptionPane.YES_OPTION) {
                        txtNome.setText(nomeSugerido);
                        if (!descricaoSugerida.isEmpty()) {
                            txtDescricao.setText(descricaoSugerida);
                        }
                        selecionarTopicoPorNome(topicoSugerido);
                    }

                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(TelaAdicionarTarefa.this,
                            "Erro ao obter sugestão da IA: " + ex.getMessage(),
                            "Erro IA", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void selecionarTopicoPorNome(String nomeTopico) {
        for (int i = 0; i < cbTopico.getItemCount(); i++) {
            Object item = cbTopico.getItemAt(i);
            if (item instanceof Modelos.Topico) {
                Modelos.Topico t = (Modelos.Topico) item;
                if (t.getNome().equalsIgnoreCase(nomeTopico.trim())) {
                    cbTopico.setSelectedIndex(i);
                    return;
                }
            }
        }
    }

    public void cadastroTarefa() {
        if (txtNome.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Primeiro escreva o nome da sua tarefa!",
                    "Campo Obrigatório",
                    JOptionPane.WARNING_MESSAGE
            );
            txtNome.requestFocus();
            return;
        }

        if (cbTopico.getSelectedIndex() == -1) {
            JOptionPane.showMessageDialog(
                    this,
                    "Por favor, selecione um Tópico para a tarefa!",
                    "Campo Obrigatório",
                    JOptionPane.WARNING_MESSAGE
            );
            cbTopico.requestFocus();
            return;
        }

        Modelos.Topico topicoSelecionado = (Modelos.Topico) cbTopico.getSelectedItem();
        int idTopico = topicoSelecionado.getId();

        double valor = 0.0;
        String valorTexto = txtValor.getText().trim();
        if (!valorTexto.isEmpty()) {
            try {
                valor = Double.parseDouble(valorTexto.replace(",", "."));
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Formato de valor numérico inválido! Use apenas números e ponto/vírgula.");
                txtValor.requestFocus();
                return;
            }
        }

        programarTarefa.requestFocusInWindow();

        LocalDateTime dataHora = programarTarefa.getDateTimePermissive();

        if (dataHora == null) {
            LocalDate data = programarTarefa.getDatePicker().getDate();
            LocalTime hora = programarTarefa.getTimePicker().getTime();
            if (data != null) {
                dataHora = (hora != null) ? LocalDateTime.of(data, hora) : data.atTime(23, 59);
            } else if (hora != null) {
                dataHora = LocalDateTime.of(LocalDate.now(), hora);
            }
        }

        LocalDate dataCriacao = LocalDate.now();
        LocalDateTime agoraComputador = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        if (dataHora != null) {
            dataHora = dataHora.truncatedTo(ChronoUnit.MINUTES);
        }

        if (dataHora != null && !dataHora.isAfter(agoraComputador)) {
            JOptionPane.showMessageDialog(
                    this,
                    "A Data/Hora Limite de Finalização deve ser maior que o horário atual!",
                    "Previsão Inválida",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String sql = "INSERT INTO t_tarefa (id_usuario, id_topico, nm_tarefa, ds_tarefa, vl_tarefa, dt_criacao, dt_previsao) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstLocal = conexao.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            int idLogado = SessaoUsuario.getInstance().getIdUsuario();
            String nome = txtNome.getText().trim();
            String descricao = txtDescricao.getText().trim();

            pstLocal.setInt(1, idLogado);
            pstLocal.setInt(2, idTopico);
            pstLocal.setString(3, nome);
            pstLocal.setString(4, descricao);
            pstLocal.setDouble(5, valor);
            pstLocal.setDate(6, java.sql.Date.valueOf(dataCriacao));

            if (dataHora != null) {
                pstLocal.setTimestamp(7, Timestamp.valueOf(dataHora));
            } else {
                pstLocal.setNull(7, java.sql.Types.TIMESTAMP);
            }

            int linhasAfetadas = pstLocal.executeUpdate();

            if (linhasAfetadas > 0) {
                if (dataHora != null) {
                    try (ResultSet rsKeys = pstLocal.getGeneratedKeys()) {
                        if (rsKeys.next()) {
                            int idGerado = rsKeys.getInt(1);
                            long segundosPrevistos = Math.max(60, Duration.between(agoraComputador, dataHora).getSeconds());
                            Modelos.GerenciadorLocal.salvarDuracaoPrevista(idGerado, Duration.ofSeconds(segundosPrevistos));
                        }
                    }
                }
                JOptionPane.showMessageDialog(this, "Tarefa adicionada com sucesso!");
            }

            if (telaPrincipal != null) {
                telaPrincipal.carregarTarefasDoBanco(idTopico);
            }

            this.dispose();

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Erro ao inserir no banco: " + e.getMessage());
        }
    }

    void setTopicoSelecionado(int idTopicoAtual) {
        for (int i = 0; i < cbTopico.getItemCount(); i++) {
            Object item = cbTopico.getItemAt(i);
            if (item instanceof Modelos.Topico) {
                Modelos.Topico t = (Modelos.Topico) item;
                if (t.getId() == idTopicoAtual) {
                    cbTopico.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    public void exibirTutorialTela() {
        String textoTutorial = "<html>"
                + "<body style='width: 360px; font-family: Segoe UI, sans-serif;'>"
                + "<h2 style='color: #FF9933; margin-bottom: 5px;'>Como Cadastrar uma Nova Tarefa</h2>"
                + "<p>Siga o passo a passo abaixo para adicionar um novo registro:</p>"
                + "<hr>"
                + "<ol>"
                + "<li><b>Sugestão IA:</b> Escreva o nome da tarefa e clique em <b>Sugestão IA</b> para que o Gemini sugira melhorias no nome, gere a descrição e escolha o tópico ideal — você decide se aceita ou não.</li>"
                + "<li><b>Nome da Tarefa:</b> Insira um título claro e direto para a atividade que pretende executar.</li>"
                + "<li><b>Descrição:</b> Detalhe os objetivos ou notas complementares sobre a tarefa (pode ser gerada pela IA).</li>"
                + "<li><b>Valor/Peso:</b> Defina uma métrica de importância numérica para o seu controle individual.</li>"
                + "<li><b>Tópico Automático:</b> O sistema pré-seleciona a categoria com base no botão clicado na tela anterior.</li>"
                + "</ol>"
                + "</body>"
                + "</html>";

        JOptionPane.showMessageDialog(this, textoTutorial, "Tutorial - Criar Tarefa", JOptionPane.INFORMATION_MESSAGE);
    }

    public TelaAdicionarTarefa(TelaTarefa telaPrincipal) {
        initComponents();

        lblMensagem.setText("Dica: Escreva o nome da tarefa e clique em 'Sugestão IA' para gerar a descrição e o tópico ideal.");

        this.telaPrincipal = telaPrincipal;

        if (this.telaPrincipal != null) {
            this.conexao = this.telaPrincipal.getConexao();
        } else {
            this.conexao = ModuloDbConecta.connector();
        }

        preencherComboTopicos();
    }

    
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblObservacao = new javax.swing.JLabel();
        lblAdicionarTarefa = new javax.swing.JLabel();
        btnAdicionarTarefa = new javax.swing.JButton();
        txtNome = new javax.swing.JTextField();
        lblDescricaoTarefa = new javax.swing.JLabel();
        lblCadPermissoes = new javax.swing.JLabel();
        txtDescricao = new javax.swing.JTextField();
        lblValor = new javax.swing.JLabel();
        lblSelecionarTopico = new javax.swing.JLabel();
        txtValor = new javax.swing.JTextField();
        btnFechar = new javax.swing.JButton();
        cbTopico = new javax.swing.JComboBox<>();
        lblMensagem = new javax.swing.JLabel();
        lblValor1 = new javax.swing.JLabel();
        programarTarefa = new com.github.lgooddatepicker.components.DateTimePicker();
        btnSugestaoIA = new javax.swing.JButton();

        lblObservacao.setText("(*) = Campos Obrigatórios.");

        lblAdicionarTarefa.setText("(*)Nome da Tarefa:");
        lblAdicionarTarefa.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N

        btnAdicionarTarefa.setText("Adicionar Tarefa");
        btnAdicionarTarefa.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        btnAdicionarTarefa.setForeground(new java.awt.Color(0, 51, 255));
        btnAdicionarTarefa.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAdicionarTarefaActionPerformed(evt);
            }
        });

        lblDescricaoTarefa.setText("Descrição da Tarefa:");
        lblDescricaoTarefa.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N

        lblCadPermissoes.setText("Nova Tarefa");
        lblCadPermissoes.setFont(new java.awt.Font("Tahoma", 1, 18)); // NOI18N
        lblCadPermissoes.setForeground(new java.awt.Color(0, 51, 255));

        lblValor.setText("Valor das Tarefa:");
        lblValor.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N

        lblSelecionarTopico.setText("(*)Selecionar Tópico:");
        lblSelecionarTopico.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N

        btnFechar.setText("Cancelar");
        btnFechar.setBackground(new java.awt.Color(255, 255, 204));
        btnFechar.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N
        btnFechar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFecharActionPerformed(evt);
            }
        });

        cbTopico.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Item 1", "Item 2", "Item 3", "Item 4", "Item 5", "Item 6", "Item 7", "Item 8", "Item 9" }));

        lblMensagem.setText("Tutorial Mensagem");
        lblMensagem.setFont(new java.awt.Font("Segoe UI", 2, 14)); // NOI18N

        lblValor1.setText("Data/Hora Limite de Finalização:");
        lblValor1.setFont(new java.awt.Font("Tahoma", 1, 12)); // NOI18N

        btnSugestaoIA.setText("Sugestão IA");
        btnSugestaoIA.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnSugestaoIA.setForeground(new java.awt.Color(255, 102, 0));
        btnSugestaoIA.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSugestaoIAActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                        .addGap(0, 210, Short.MAX_VALUE)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblObservacao)
                            .addGroup(layout.createSequentialGroup()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(lblValor1, javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(lblValor, javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(lblDescricaoTarefa, javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(lblAdicionarTarefa, javax.swing.GroupLayout.Alignment.TRAILING)
                                    .addComponent(lblSelecionarTopico, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.PREFERRED_SIZE, 128, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(lblCadPermissoes, javax.swing.GroupLayout.Alignment.TRAILING))
                                .addGap(18, 18, 18)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                    .addComponent(txtNome, javax.swing.GroupLayout.PREFERRED_SIZE, 212, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(txtDescricao, javax.swing.GroupLayout.PREFERRED_SIZE, 404, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(txtValor, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addComponent(cbTopico, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                    .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                        .addGroup(layout.createSequentialGroup()
                                            .addComponent(btnSugestaoIA)
                                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                            .addComponent(btnAdicionarTarefa))
                                        .addComponent(programarTarefa, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))))
                        .addGap(68, 68, 68))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblMensagem)
                        .addGap(0, 0, Short.MAX_VALUE))))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(btnFechar, javax.swing.GroupLayout.PREFERRED_SIZE, 154, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(334, 334, 334))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(31, 31, 31)
                .addComponent(lblCadPermissoes, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(65, 65, 65)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblSelecionarTopico)
                    .addComponent(cbTopico, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblAdicionarTarefa)
                    .addComponent(txtNome, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblDescricaoTarefa)
                    .addComponent(txtDescricao, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtValor, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblValor))
                .addGap(18, 18, 18)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblValor1)
                    .addComponent(programarTarefa, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(28, 28, 28)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnAdicionarTarefa)
                    .addComponent(btnSugestaoIA))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, 78, Short.MAX_VALUE)
                .addComponent(btnFechar)
                .addGap(26, 26, 26)
                .addComponent(lblObservacao)
                .addGap(61, 61, 61)
                .addComponent(lblMensagem)
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnAdicionarTarefaActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAdicionarTarefaActionPerformed
        // TODO add your handling code here:
        cadastroTarefa();
    }//GEN-LAST:event_btnAdicionarTarefaActionPerformed

    private void btnFecharActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnFecharActionPerformed
        // TODO add your handling code here:
        this.dispose();  
    }//GEN-LAST:event_btnFecharActionPerformed

    private void btnSugestaoIAActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSugestaoIAActionPerformed
        // TODO add your handling code here:
        solicitarSugestaoIA();
    }//GEN-LAST:event_btnSugestaoIAActionPerformed


    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAdicionarTarefa;
    private javax.swing.JButton btnFechar;
    private javax.swing.JButton btnSugestaoIA;
    private javax.swing.JComboBox<String> cbTopico;
    private javax.swing.JLabel lblAdicionarTarefa;
    private javax.swing.JLabel lblCadPermissoes;
    private javax.swing.JLabel lblDescricaoTarefa;
    private javax.swing.JLabel lblMensagem;
    private javax.swing.JLabel lblObservacao;
    private javax.swing.JLabel lblSelecionarTopico;
    private javax.swing.JLabel lblValor;
    private javax.swing.JLabel lblValor1;
    private com.github.lgooddatepicker.components.DateTimePicker programarTarefa;
    private javax.swing.JTextField txtDescricao;
    private javax.swing.JTextField txtNome;
    private javax.swing.JTextField txtValor;
    // End of variables declaration//GEN-END:variables

}
