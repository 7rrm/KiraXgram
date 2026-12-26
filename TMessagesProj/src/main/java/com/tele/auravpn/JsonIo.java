package com.tele.auravpn;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Minimal JSON-over-HTTP helper used by the WARP/MASQUE registrar. */
final class JsonIo {
    private JsonIo() {
    }

    static JSONObject optObject(JSONObject json, String key) {
        JSONObject value = json.optJSONObject(key);
        return value == null ? new JSONObject() : value;
    }

    static JSONObject requireObject(JSONObject json, String key) throws JSONException {
        return json.getJSONObject(key);
    }

    static String readBody(HttpURLConnection connection) throws IOException {
        InputStream inputStream = connection.getInputStream();
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            inputStream.close();
        }
    }

    /** One HTTP response: status code plus parsed body (or an empty object). */
    static final class Reply {
        final String bodyText;
        final JSONObject json;
        final int status;

        Reply(int status, String bodyText, JSONObject json) {
            this.status = status;
            this.bodyText = bodyText;
            this.json = json;
        }
    }

    static Reply request(String method, String url, Map<String, List<String>> headers, JSONObject body) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        try {
            connection.setRequestMethod(method);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);
            if (headers != null) {
                for (Map.Entry<String, List<String>> entry : headers.entrySet()) {
                    for (String value : entry.getValue()) {
                        connection.addRequestProperty(entry.getKey(), value);
                    }
                }
            }
            if (body != null) {
                connection.setDoOutput(true);
                OutputStreamWriter writer = new OutputStreamWriter(connection.getOutputStream(), StandardCharsets.UTF_8);
                writer.write(body.toString());
                writer.close();
            }
            int status = connection.getResponseCode();
            String text = readBody(connection);
            JSONObject json;
            try {
                json = new JSONObject(text);
            } catch (Exception unused) {
                json = new JSONObject();
            }
            return new Reply(status, text, json);
        } finally {
            connection.disconnect();
        }
    }

    static JSONArray stringArray(List<String> values) {
        return new JSONArray(values);
    }
}
