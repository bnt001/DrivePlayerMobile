package io.github.bnt001.driveplayermobile;

import static io.github.bnt001.driveplayermobile.Library.*;

import java.io.*;
import java.net.*;
import org.json.*;

// Only app-built Drive endpoints. Never return a raw error body, account or file ID to the UI.
class WriteApi {
  HttpURLConnection connect(String url) throws IOException {
    if (!url.startsWith("https://www.googleapis.com/drive/v3/")
        && !url.startsWith("https://www.googleapis.com/upload/drive/v3/"))
      throw new SecurityException();
    HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
    h.setInstanceFollowRedirects(false);
    return h;
  }

  static class Rejection extends Drive.Problem {
    final int status;
    final String reason;

    Rejection(int status, String reason, String step) {
      super(
          step
              + " · "
              + (reason.isEmpty() ? "" : reason + " · ")
              + (reason.equals("insufficientPermissions")
                      || reason.equals("ACCESS_TOKEN_SCOPE_INSUFFICIENT")
                  ? "HTTP "
                      + status
                      + " · "
                      + t(
                          "Drive yazma izni eksik. Bağlı hesapla drive.file iznini kontrol et.",
                          "Drive write permission missing. Check drive.file for the connected"
                              + " account.")
                  : Drive.apiError(status, reason)));
      this.status = status;
      this.reason = reason;
    }

    boolean needsPicker() {
      return status == 404 || status == 403 && reason.equals("appNotAuthorizedToFile");
    }
  }

  static Rejection rejection(HttpURLConnection h, String step) throws IOException {
    int status = h.getResponseCode();
    String reason = "";
    try (InputStream err = h.getErrorStream()) {
      if (err != null) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] block = new byte[1024];
        int n;
        while (buffer.size() < 16384 && (n = err.read(block)) != -1) buffer.write(block, 0, n);
        JSONObject error = new JSONObject(buffer.toString("UTF-8")).getJSONObject("error");
        JSONArray errors = error.optJSONArray("errors");
        String value =
            errors == null || errors.length() == 0
                ? error.optString("status")
                : errors.getJSONObject(0).optString("reason");
        switch (value) {
          case "insufficientFilePermissions":
          case "appNotAuthorizedToFile":
          case "authError":
          case "storageQuotaExceeded":
          case "rateLimitExceeded":
          case "userRateLimitExceeded":
          case "insufficientPermissions":
          case "accessNotConfigured":
          case "notFound":
          case "ACCESS_TOKEN_SCOPE_INSUFFICIENT":
          case "domainPolicy":
          case "PERMISSION_DENIED":
            reason = value;
        }
      }
    } catch (Exception ignored) {
    }
    return new Rejection(status, reason, step);
  }

  JSONObject info(String token, String path) throws Exception {
    HttpURLConnection h = connect("https://www.googleapis.com/drive/v3/" + path);
    try {
      h.setConnectTimeout(15000);
      h.setReadTimeout(20000);
      h.setRequestProperty("Authorization", "Bearer " + token);
      if (h.getResponseCode() != 200)
        throw rejection(h, path.startsWith("about") ? "about.get" : "files.get");
      return new JSONObject(Drive.read(h));
    } finally {
      h.disconnect();
    }
  }
}
