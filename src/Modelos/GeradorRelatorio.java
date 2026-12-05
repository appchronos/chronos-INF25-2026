package Modelos;

import java.awt.Component;
import java.awt.Desktop;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.TableModel;

public class GeradorRelatorio {

    public static void exportarRelatorio(Component parent, String tituloRelatorio, Map<String, String> resumoCards, JTable tabela) {
        if (tabela == null || tabela.getRowCount() == 0) {
            JOptionPane.showMessageDialog(parent, "Não há dados na tabela para gerar o relatório.", "Aviso", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String nomeLimpo = tituloRelatorio.replaceAll("[^a-zA-Z0-9]", "_").toLowerCase();
        String dataArq = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"));

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Salvar Relatório");
        chooser.setSelectedFile(new File("relatorio_" + nomeLimpo + "_" + dataArq + ".html"));
        chooser.setFileFilter(new FileNameExtensionFilter("Relatório HTML (*.html)", "html"));

        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File arquivo = chooser.getSelectedFile();
        if (!arquivo.getName().toLowerCase().endsWith(".html")) {
            arquivo = new File(arquivo.getAbsolutePath() + ".html");
        }

        try {
            gerarArquivoHTML(arquivo, tituloRelatorio, resumoCards, tabela);

            int abrir = JOptionPane.showConfirmDialog(
                    parent,
                    "Relatório salvo com sucesso em:\n" + arquivo.getAbsolutePath() + "\n\nDeseja abrir o relatório agora?",
                    "Relatório Gerado",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.INFORMATION_MESSAGE
            );

            if (abrir == JOptionPane.YES_OPTION && Desktop.isDesktopSupported()) {
                Desktop desktop = Desktop.getDesktop();
                if (desktop.isSupported(Desktop.Action.BROWSE)) {
                    desktop.browse(arquivo.toURI());
                } else if (desktop.isSupported(Desktop.Action.OPEN)) {
                    desktop.open(arquivo);
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(parent, "Erro ao gerar relatório: " + e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void gerarArquivoHTML(File arquivo, String titulo, Map<String, String> cards, JTable tabela) throws Exception {
        String usuario = SessaoUsuario.getInstance().getNomeUsuario() != null
                ? SessaoUsuario.getInstance().getNomeUsuario() : "Usuário";
        String dataEmissao = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang='pt-BR'><head><meta charset='UTF-8'>");
        html.append("<title>").append(titulo).append("</title>");
        html.append("<style>");
        html.append("body { font-family: 'Segoe UI', Arial, sans-serif; margin: 30px; color: #222; }");
        html.append(".header { border-bottom: 3px solid #0033FF; padding-bottom: 10px; margin-bottom: 20px; display: flex; justify-content: space-between; align-items: center; }");
        html.append(".header h1 { color: #0033FF; margin: 0; font-size: 22px; }");
        html.append(".meta { font-size: 12px; color: #555; text-align: right; }");
        html.append(".cards { display: flex; gap: 15px; margin-bottom: 25px; flex-wrap: wrap; }");
        html.append(".card { background: #f4f6fb; border-left: 4px solid #0033FF; padding: 12px 18px; border-radius: 6px; min-width: 160px; }");
        html.append(".card-title { font-size: 12px; color: #555; font-weight: bold; }");
        html.append(".card-val { font-size: 18px; color: #111; font-weight: bold; margin-top: 4px; }");
        html.append("table { width: 100%; border-collapse: collapse; margin-top: 10px; font-size: 13px; }");
        html.append("th { background-color: #0033FF; color: white; text-align: left; padding: 10px; }");
        html.append("td { border-bottom: 1px solid #ddd; padding: 8px 10px; }");
        html.append("tr:nth-child(even) { background-color: #f9f9f9; }");
        html.append(".btn-print { background: #FF6600; color: white; border: none; padding: 10px 18px; border-radius: 5px; cursor: pointer; font-weight: bold; margin-bottom: 15px; }");
        html.append("@media print { .btn-print { display: none; } }");
        html.append("</style></head><body>");

        html.append("<button class='btn-print' onclick='window.print()'>Imprimir / Salvar em PDF</button>");
        html.append("<div class='header'><div><h1>Chronos - ").append(titulo).append("</h1></div>");
        html.append("<div class='meta'><b>Usuário:</b> ").append(usuario).append("<br><b>Emissão:</b> ").append(dataEmissao).append("</div></div>");

        if (cards != null && !cards.isEmpty()) {
            html.append("<div class='cards'>");
            for (Map.Entry<String, String> entry : cards.entrySet()) {
                html.append("<div class='card'><div class='card-title'>").append(entry.getKey())
                        .append("</div><div class='card-val'>").append(entry.getValue()).append("</div></div>");
            }
            html.append("</div>");
        }

        TableModel model = tabela.getModel();
        html.append("<table><thead><tr>");
        for (int c = 0; c < model.getColumnCount(); c++) {
            html.append("<th>").append(model.getColumnName(c)).append("</th>");
        }
        html.append("</tr></thead><tbody>");

        for (int r = 0; r < model.getRowCount(); r++) {
            html.append("<tr>");
            for (int c = 0; c < model.getColumnCount(); c++) {
                Object val = model.getValueAt(r, c);
                html.append("<td>").append(val != null ? val.toString() : "").append("</td>");
            }
            html.append("</tr>");
        }
        html.append("</tbody></table></body></html>");

        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(arquivo), StandardCharsets.UTF_8))) {
            writer.write(html.toString());
        }
    }
}
