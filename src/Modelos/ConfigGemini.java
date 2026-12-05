package Modelos;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class ConfigGemini {

    // Cole aqui a mesma chave válida utilizada no seu config.php
    private static final String API_KEY = "Sua Chave aqui né";

    private static final String MODELO = "gemini-3.5-flash-lite";
    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/";

    // Mesmos timeouts do IA.php (15s conexão / 60s geração / 25s teste leve)
    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_GERACAO_MS = 60000;
    private static final int READ_TIMEOUT_TESTE_MS = 25000;

    public static String getApiKey() {
        String envKey = System.getenv("GEMINI_API_KEY");
        if (API_KEY != null && !API_KEY.trim().isEmpty()
                && !API_KEY.equals("SUA_CHAVE_AQUI")
                && !API_KEY.equals("COLE_SUA_CHAVE_API_GEMINI_AQUI")) {
            return API_KEY.trim();
        }
        return envKey != null ? envKey.trim() : "";
    }

    public static String getModelo() {
        return MODELO;
    }

    /**
     * Equivalente ao testarConexao() do IA.php: Faz GET no endpoint do modelo
     * usando x-goog-api-key (15s connect / 25s read) sem gastar tokens.
     */
    public static boolean testarConexao() {
        String chave = getApiKey();
        if (chave.isEmpty()) {
            return false;
        }
        HttpURLConnection conn = null;
        try {
            URL url = new URL(BASE_URL + MODELO);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("x-goog-api-key", chave);
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_TESTE_MS);

            int httpCode = conn.getResponseCode();
            return httpCode == 200;
        } catch (Exception e) {
            return false;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * Equivalente ao enviarRequisicaoGemini() do IA.php: Envia POST para
     * :generateContent usando cabeçalho x-goog-api-key e timeout de 15s/60s.
     */
    public static String consultarGemini(String prompt) throws Exception {
        String chave = getApiKey();
        if (chave.isEmpty()) {
            throw new IllegalStateException("Chave de API Gemini não configurada em ConfigGemini.java.");
        }

        String promptPtBr = "Responda OBRIGATORIAMENTE em Português do Brasil (pt-BR).\n\n" + prompt;
        String payloadJson = "{\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":"
                + escaparJson(promptPtBr) + "}]}],\"generationConfig\":{\"temperature\":0.3}}";

        HttpURLConnection conn = null;
        try {
            URL url = new URL(BASE_URL + MODELO + ":generateContent");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("x-goog-api-key", chave);
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_GERACAO_MS);
            conn.setDoOutput(true);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(payloadJson.getBytes(StandardCharsets.UTF_8));
            }

            int httpCode = conn.getResponseCode();

            if (httpCode == 429) {
                throw new RuntimeException("Limite de requisições da API Gemini atingido (Erro 429). Aguarde cerca de 60 segundos e tente novamente.");
            }

            if (httpCode != 200) {
                String erroDetalhe = lerStream(conn.getErrorStream());
                throw new RuntimeException("A API Gemini retornou erro HTTP " + httpCode + (erroDetalhe.isEmpty() ? "" : ": " + erroDetalhe));
            }

            String respostaBruta = lerStream(conn.getInputStream());
            String textoExtraido = extrairTextoResposta(respostaBruta);

            if (textoExtraido == null || textoExtraido.trim().isEmpty()) {
                throw new RuntimeException("Resposta da API Gemini não contém texto válido.");
            }

            return textoExtraido;
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String lerStream(java.io.InputStream is) {
        if (is == null) {
            return "";
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String linha;
            while ((linha = br.readLine()) != null) {
                sb.append(linha);
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static String escaparJson(String texto) {
        if (texto == null) {
            return "\"\"";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append("\"");
        return sb.toString();
    }

    private static String extrairTextoResposta(String json) {
        int idxText = json.indexOf("\"text\"");
        if (idxText == -1) {
            return null;
        }
        int idxDoisPontos = json.indexOf(":", idxText);
        int idxAbreAspas = json.indexOf("\"", idxDoisPontos + 1);
        if (idxAbreAspas == -1) {
            return null;
        }

        StringBuilder resultado = new StringBuilder();
        boolean escapado = false;
        for (int i = idxAbreAspas + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escapado) {
                switch (c) {
                    case 'n':
                        resultado.append('\n');
                        break;
                    case 'r':
                        resultado.append('\r');
                        break;
                    case 't':
                        resultado.append('\t');
                        break;
                    case '"':
                        resultado.append('"');
                        break;
                    case '\\':
                        resultado.append('\\');
                        break;
                    case 'u':
                        if (i + 4 < json.length()) {
                            String hex = json.substring(i + 1, i + 5);
                            try {
                                resultado.append((char) Integer.parseInt(hex, 16));
                                i += 4;
                            } catch (NumberFormatException e) {
                                resultado.append("\\u").append(hex);
                                i += 4;
                            }
                        }
                        break;
                    default:
                        resultado.append(c);
                        break;
                }
                escapado = false;
            } else if (c == '\\') {
                escapado = true;
            } else if (c == '"') {
                break;
            } else {
                resultado.append(c);
            }
        }
        return resultado.toString().trim();
    }
}
