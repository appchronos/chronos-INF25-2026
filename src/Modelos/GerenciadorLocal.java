package Modelos;

import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class GerenciadorLocal {
    
    private static java.io.File obterArquivoMonitoramento(int idUsuario) {
        String pastaUsuario = System.getProperty("user.home");
        return new java.io.File(pastaUsuario, ".chronos_monitoramento_u" + idUsuario + ".properties");
    }

    public static void salvarConfiguracaoMonitoramento(int idUsuario, int idTarefa, double alvo, double min, double max) {
        java.util.Properties props = new java.util.Properties();
        props.setProperty("id_tarefa", String.valueOf(idTarefa));
        props.setProperty("alvo", String.valueOf(alvo));
        props.setProperty("min", String.valueOf(min));
        props.setProperty("max", String.valueOf(max));

        try (java.io.FileOutputStream out = new java.io.FileOutputStream(obterArquivoMonitoramento(idUsuario))) {
            props.store(out, "Configuracao de Monitoramento Diario - Chronos");
        } catch (java.io.IOException e) {
            System.err.println("Erro ao salvar monitoramento local: " + e.getMessage());
        }
    }

    public static double[] carregarConfiguracaoMonitoramento(int idUsuario) {
        java.io.File arquivo = obterArquivoMonitoramento(idUsuario);
        if (!arquivo.exists()) {
            return null;
        }
        java.util.Properties props = new java.util.Properties();
        try (java.io.FileInputStream in = new java.io.FileInputStream(arquivo)) {
            props.load(in);
            double idTarefa = Double.parseDouble(props.getProperty("id_tarefa", "-1"));
            double alvo = Double.parseDouble(props.getProperty("alvo", "0"));
            double min = Double.parseDouble(props.getProperty("min", "0"));
            double max = Double.parseDouble(props.getProperty("max", "0"));
            return new double[]{idTarefa, alvo, min, max};
        } catch (Exception e) {
            return null;
        }
    }

    public static void removerConfiguracaoMonitoramento(int idUsuario) {
        java.io.File arquivo = obterArquivoMonitoramento(idUsuario);
        if (arquivo.exists()) {
            arquivo.delete();
        }
    }

    private static final Set<Integer> tarefasConcluidasLocalmente = Collections.synchronizedSet(new HashSet<>());
    private static final Map<Integer, Duration> duracoesPrevistas = Collections.synchronizedMap(new HashMap<>());

    private static String ultimoUsuarioLogado = "";

    public static void salvarDuracaoPrevista(int idTarefa, Duration duracao) {
        if (duracao != null) {
            duracoesPrevistas.put(idTarefa, duracao);
        }
    }

    public static Duration obterDuracaoPrevista(int idTarefa) {
        return duracoesPrevistas.get(idTarefa);
    }

    public static void marcarComoConcluida(int idTarefa) {
        tarefasConcluidasLocalmente.add(idTarefa);
    }

    public static void desmarcarComoConcluida(int idTarefa) {
        tarefasConcluidasLocalmente.remove(idTarefa);
    }

    public static boolean tarefaConcluidaLocalmente(int idTarefa) {
        return tarefasConcluidasLocalmente.contains(idTarefa);
    }

    public static void limparCache() {
        tarefasConcluidasLocalmente.clear();
        duracoesPrevistas.clear();
        ultimoUsuarioLogado = "";
        System.out.println("Cache local limpo com sucesso!");
    }

    public static void verificarEMudarUsuario(String usuarioAtual) {
        if (usuarioAtual == null || usuarioAtual.trim().isEmpty()) {
            limparCache();
            return;
        }

        if (!usuarioAtual.equals(ultimoUsuarioLogado)) {
            tarefasConcluidasLocalmente.clear();
            duracoesPrevistas.clear();
            ultimoUsuarioLogado = usuarioAtual;
            System.out.println("Usuário mudou! Cache local de tarefas foi resetado.");
        } else {
            System.out.println("Mesmo usuário local. Cache mantido.");
        }
    }
}
