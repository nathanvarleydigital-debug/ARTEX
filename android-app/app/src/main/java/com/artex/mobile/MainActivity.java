package com.artex.mobile;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(13, 16, 20);
    private static final int PANEL = Color.rgb(24, 29, 35);
    private static final int PANEL_LIGHT = Color.rgb(34, 41, 49);
    private static final int TEXT = Color.rgb(236, 239, 242);
    private static final int MUTED = Color.rgb(148, 158, 168);
    private static final int ORANGE = Color.rgb(255, 104, 49);
    private static final int GREEN = Color.rgb(101, 214, 154);
    private static final int RED = Color.rgb(255, 102, 102);
    private static final int MAX_RESPONSE_BYTES = 2 * 1024 * 1024;
    private static final String PREFS = "artex_field";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private String baseUrl = "";
    private String token;
    private String currentTab = "overview";
    private JSONArray tasks = new JSONArray();
    private JSONArray findings = new JSONArray();
    private String taskError;
    private String findingError;
    private LinearLayout root;
    private LinearLayout content;
    private TextView message;
    private EditText serverInput;
    private EditText usernameInput;
    private EditText passwordInput;
    private Button loginButton;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        baseUrl = getPreferences(Context.MODE_PRIVATE).getString("server", "");
        showLogin();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private void showLogin() {
        root = page();
        root.setPadding(dp(24), dp(28), dp(24), dp(24));
        applySystemInsets(root, dp(28), dp(24));
        root.addView(brandBlock(), matchWrap());
        addSpace(root, 38);
        root.addView(label("SECURE MOBILE ACCESS", 11, ORANGE, true), matchWrap());
        addSpace(root, 10);
        root.addView(label("Your ARTEX, in the field.", 28, TEXT, true), matchWrap());
        addSpace(root, 8);
        root.addView(label("A read-only companion for authorized assessment status and findings.", 15, MUTED, false), matchWrap());
        addSpace(root, 28);

        serverInput = input("ARTEX server URL  ·  https://…", false);
        serverInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        serverInput.setText(baseUrl);
        root.addView(serverInput, matchWrap());
        addSpace(root, 12);
        usernameInput = input("Username", false);
        usernameInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        root.addView(usernameInput, matchWrap());
        addSpace(root, 12);
        passwordInput = input("Password", true);
        passwordInput.setSaveEnabled(false);
        root.addView(passwordInput, matchWrap());
        addSpace(root, 18);

        loginButton = button("CONNECT TO ARTEX", ORANGE, Color.BLACK);
        loginButton.setOnClickListener(v -> login());
        root.addView(loginButton, matchWrap());
        addSpace(root, 14);
        message = label("TLS is required. Your password is never saved; the session token stays in memory.", 12, MUTED, false);
        root.addView(message, matchWrap());
        addSpace(root, 28);
        root.addView(label("ARTEX × KALI-INSPIRED FIELD UI", 11, MUTED, true), matchWrap());
        setContentView(root);
        root.requestApplyInsets();
    }

    private void showDashboard() {
        root = page();
        root.setPadding(dp(20), dp(16), dp(20), dp(10));
        applySystemInsets(root, dp(16), dp(10));
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(brandBlock(), new LinearLayout.LayoutParams(0, -2, 1));
        Button refresh = button("↻", PANEL_LIGHT, TEXT);
        refresh.setOnClickListener(v -> loadData());
        header.addView(refresh, new LinearLayout.LayoutParams(dp(48), dp(44)));
        root.addView(header, matchWrap());
        addSpace(root, 22);

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        addNav(nav, "OVERVIEW", "overview");
        addNav(nav, "TASKS", "tasks");
        addNav(nav, "FINDINGS", "findings");
        root.addView(nav, matchWrap());
        addSpace(root, 14);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.setFillViewport(true);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        addSpace(root, 8);

        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        TextView status = label("●  CONNECTED  ·  READ ONLY", 10, GREEN, true);
        footer.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        Button logout = button("SIGN OUT", PANEL_LIGHT, MUTED);
        logout.setOnClickListener(v -> logout());
        footer.addView(logout, new LinearLayout.LayoutParams(-2, dp(40)));
        root.addView(footer, matchWrap());
        setContentView(root);
        root.requestApplyInsets();
        renderTab();
    }

    private void addNav(LinearLayout nav, String title, String tab) {
        Button button = button(title, currentTab.equals(tab) ? ORANGE : PANEL, currentTab.equals(tab) ? Color.BLACK : MUTED);
        button.setTextSize(10);
        button.setOnClickListener(v -> {
            currentTab = tab;
            showDashboard();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(44), 1);
        params.setMargins(dp(2), 0, dp(2), 0);
        nav.addView(button, params);
    }

    private void renderTab() {
        content.removeAllViews();
        if ("overview".equals(currentTab)) renderOverview();
        else if ("tasks".equals(currentTab)) renderTasks();
        else renderFindings();
    }

    private void renderOverview() {
        int running = 0;
        int activeFindings = 0;
        for (int i = 0; i < tasks.length(); i++) {
            JSONObject item = tasks.optJSONObject(i);
            if (item == null) continue;
            String status = item.optString("status", "");
            if ("running".equals(status) || "queued".equals(status) || "paused".equals(status)) running++;
            JSONObject counts = item.optJSONObject("findings");
            if (counts != null) activeFindings += counts.optInt("critical") + counts.optInt("high");
        }
        content.addView(label("FIELD OVERVIEW", 12, ORANGE, true), matchWrap());
        addSpace(content, 12);
        addStat("ASSESSMENTS", String.valueOf(tasks.length()), "registered ARTEX tasks", TEXT);
        addSpace(content, 10);
        addStat("ACTIVE", String.valueOf(running), "running, queued, or paused", GREEN);
        addSpace(content, 10);
        addStat("CRITICAL + HIGH", String.valueOf(activeFindings), "from task summaries", ORANGE);
        addSpace(content, 22);
        content.addView(label("RECENT ASSESSMENTS", 12, MUTED, true), matchWrap());
        addSpace(content, 10);
        if (taskError != null) errorCard(taskError);
        else if (tasks.length() == 0) cardText("No assessments found.", "Create and manage assessments in the ARTEX web console.");
        else {
            for (int i = 0; i < Math.min(tasks.length(), 4); i++) {
                JSONObject task = tasks.optJSONObject(i);
                if (task != null) taskCard(task);
            }
        }
        addSpace(content, 18);
        content.addView(label("MOBILE SAFETY", 12, MUTED, true), matchWrap());
        addSpace(content, 10);
        cardText("Status and evidence only", "This app does not expose a shell, launch Kali tools, or start/modify assessment work.");
    }

    private void renderTasks() {
        content.addView(label("ASSESSMENTS", 12, ORANGE, true), matchWrap());
        addSpace(content, 6);
        content.addView(label("Read-only task status from your ARTEX server.", 13, MUTED, false), matchWrap());
        addSpace(content, 12);
        if (taskError != null) errorCard(taskError);
        else if (tasks.length() == 0) cardText("No assessments found.", "Your task list is currently empty.");
        else for (int i = 0; i < tasks.length(); i++) {
            JSONObject task = tasks.optJSONObject(i);
            if (task != null) taskCard(task);
        }
    }

    private void renderFindings() {
        content.addView(label("FINDINGS", 12, ORANGE, true), matchWrap());
        addSpace(content, 6);
        content.addView(label("Latest 50 findings, ordered by severity.", 13, MUTED, false), matchWrap());
        addSpace(content, 12);
        if (findingError != null) errorCard(findingError);
        else if (findings.length() == 0) cardText("No findings available.", "ARTEX has not returned any findings for this account.");
        else for (int i = 0; i < findings.length(); i++) {
            JSONObject finding = findings.optJSONObject(i);
            if (finding != null) findingCard(finding);
        }
    }

    private void taskCard(JSONObject task) {
        LinearLayout card = card();
        String title = task.optString("name", "").trim();
        if (title.isEmpty()) title = task.optString("description", "Assessment");
        card.addView(label(title, 16, TEXT, true), matchWrap());
        addSpace(card, 7);
        String status = task.optString("status", "unknown").toUpperCase();
        card.addView(label(status + "   ·   TASK " + task.optString("id", "—"), 11, statusColor(status), true), matchWrap());
        JSONObject counts = task.optJSONObject("findings");
        if (counts != null) {
            addSpace(card, 7);
            card.addView(label("CRITICAL " + counts.optInt("critical") + "    HIGH " + counts.optInt("high")
                    + "    MED " + counts.optInt("medium") + "    LOW " + counts.optInt("low"), 11, MUTED, true), matchWrap());
        }
        addCardToContent(card);
    }

    private void findingCard(JSONObject finding) {
        LinearLayout card = card();
        String severity = finding.optString("severity", "unknown").toUpperCase();
        card.addView(label(severity + "  /  " + finding.optString("status", "unknown").toUpperCase(), 10,
                severityColor(severity), true), matchWrap());
        addSpace(card, 7);
        String title = finding.optString("name", finding.optString("vulnclass", "Finding"));
        card.addView(label(title, 15, TEXT, true), matchWrap());
        String summary = finding.optString("summary", "").trim();
        if (!summary.isEmpty()) {
            addSpace(card, 6);
            card.addView(label(summary, 13, MUTED, false), matchWrap());
        }
        String taskId = finding.optString("task_id", "");
        if (!taskId.isEmpty()) {
            addSpace(card, 8);
            card.addView(label("TASK " + taskId, 10, MUTED, true), matchWrap());
        }
        addCardToContent(card);
    }

    private void addStat(String title, String value, String caption, int color) {
        LinearLayout stat = card();
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView number = label(value, 34, color, true);
        row.addView(number, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(label(title, 10, MUTED, true), wrapWrap());
        stat.addView(row, matchWrap());
        addSpace(stat, 2);
        stat.addView(label(caption, 12, MUTED, false), matchWrap());
        addCardToContent(stat);
    }

    private void cardText(String title, String body) {
        LinearLayout item = card();
        item.addView(label(title, 15, TEXT, true), matchWrap());
        addSpace(item, 6);
        item.addView(label(body, 13, MUTED, false), matchWrap());
        addCardToContent(item);
    }

    private void errorCard(String detail) {
        LinearLayout item = card();
        item.addView(label("Could not load data", 15, RED, true), matchWrap());
        addSpace(item, 6);
        item.addView(label(detail, 13, MUTED, false), matchWrap());
        addCardToContent(item);
    }

    private void addCardToContent(View view) {
        LinearLayout.LayoutParams params = matchWrap();
        params.bottomMargin = dp(10);
        content.addView(view, params);
    }

    private void loadData() {
        if (token == null) return;
        messageText("Refreshing ARTEX data…");
        executor.execute(() -> {
            JSONArray nextTasks = null;
            JSONArray nextFindings = null;
            String nextTaskError = null;
            String nextFindingError = null;
            boolean unauthorized = false;
            try {
                JSONObject response = new JSONObject(request("/api/tasks", token, null));
                nextTasks = response.optJSONArray("tasks");
                if (nextTasks == null) nextTasks = new JSONArray();
            } catch (Exception e) {
                nextTaskError = errorText(e);
                unauthorized = isUnauthorized(e);
            }
            try {
                JSONObject response = new JSONObject(request("/api/exploration/findings?page=1&limit=50&sort=severity", token, null));
                nextFindings = response.optJSONArray("items");
                if (nextFindings == null) nextFindings = new JSONArray();
            } catch (Exception e) {
                nextFindingError = errorText(e);
                unauthorized |= isUnauthorized(e);
            }
            JSONArray finalTasks = nextTasks;
            JSONArray finalFindings = nextFindings;
            String finalTaskError = nextTaskError;
            String finalFindingError = nextFindingError;
            boolean finalUnauthorized = unauthorized;
            runOnUiThread(() -> {
                if (token == null || isFinishing()) return;
                if (finalUnauthorized) {
                    token = null;
                    tasks = new JSONArray();
                    findings = new JSONArray();
                    showLogin();
                    messageText("Your ARTEX session expired. Sign in again.");
                    return;
                }
                if (finalTasks != null) tasks = finalTasks;
                if (finalFindings != null) findings = finalFindings;
                taskError = finalTaskError;
                findingError = finalFindingError;
                showDashboard();
            });
        });
    }

    private void login() {
        String url = serverInput.getText().toString().trim();
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString();
        try {
            baseUrl = validateServerUrl(url);
        } catch (IllegalArgumentException e) {
            messageText(e.getMessage());
            return;
        }
        if (username.isEmpty() || password.isEmpty()) {
            messageText("Enter your ARTEX username and password.");
            return;
        }
        loginButton.setEnabled(false);
        messageText("Connecting securely…");
        executor.execute(() -> {
            String result = null;
            String failure = null;
            try {
                JSONObject body = new JSONObject();
                body.put("username", username);
                body.put("password", password);
                JSONObject response = new JSONObject(request("/api/auth/login", null, body.toString()));
                result = response.optString("token", "");
                if (result.isEmpty()) failure = "The server did not return a session token.";
            } catch (Exception e) {
                failure = errorText(e);
            }
            String finalToken = result;
            String finalFailure = failure;
            runOnUiThread(() -> {
                if (isFinishing()) return;
                loginButton.setEnabled(true);
                if (finalToken == null || finalToken.isEmpty()) {
                    passwordInput.setText("");
                    messageText(finalFailure == null ? "Unable to connect." : finalFailure);
                    return;
                }
                token = finalToken;
                getPreferences(Context.MODE_PRIVATE).edit().putString("server", baseUrl).apply();
                passwordInput.setText("");
                currentTab = "overview";
                showDashboard();
                loadData();
            });
        });
    }

    private void logout() {
        String oldToken = token;
        token = null;
        tasks = new JSONArray();
        findings = new JSONArray();
        taskError = null;
        findingError = null;
        showLogin();
        if (oldToken != null) {
            executor.execute(() -> {
                boolean revoked = false;
                try {
                    request("/api/auth/logout", oldToken, "{}");
                    revoked = true;
                } catch (Exception e) {
                    // The local token is already cleared; the server session expires normally.
                }
                String result = revoked ? "Signed out. Server session revoked."
                        : "Signed out on this device. Server revocation failed; the session will expire normally.";
                runOnUiThread(() -> {
                    if (token == null && loginButton != null && loginButton.isEnabled()) messageText(result);
                });
            });
        }
    }

    private String request(String path, String authToken, String body) throws Exception {
        URL url = URI.create(baseUrl).resolve(path).toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(12000);
        connection.setReadTimeout(12000);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept", "application/json");
        if (authToken != null) connection.setRequestProperty("Authorization", "Bearer " + authToken);
        if (body != null) {
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }
        try {
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
            String response = stream == null ? "" : readLimited(stream);
            if (status < 200 || status >= 300) {
                String detail = "HTTP " + status;
                try {
                    String serverError = new JSONObject(response).optString("error", "");
                    if (!serverError.isEmpty()) detail = serverError;
                } catch (JSONException ignored) {
                    // Keep the HTTP status when the server response is not JSON.
                }
                throw new ApiException(detail, status);
            }
            return response;
        } finally {
            connection.disconnect();
        }
    }

    private String readLimited(InputStream input) throws Exception {
        try (InputStream stream = input; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int total = 0;
            int count;
            while ((count = stream.read(buffer)) != -1) {
                total += count;
                if (total > MAX_RESPONSE_BYTES) throw new IllegalStateException("Server response exceeded the 2 MB safety limit.");
                output.write(buffer, 0, count);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }

    private String validateServerUrl(String input) {
        URI uri;
        try {
            uri = URI.create(input);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Enter a valid server URL, such as https://artex.example.com.");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null
                || (uri.getPath() != null && !uri.getPath().isEmpty() && !"/".equals(uri.getPath()))) {
            throw new IllegalArgumentException("Use an HTTPS server URL with no path, query, or credentials.");
        }
        return "https://" + uri.getRawAuthority();
    }

    private String errorText(Exception error) {
        String value = error.getMessage();
        if (isUnauthorized(error)) {
            return "Incorrect username or password.";
        }
        if (error instanceof ApiException && ((ApiException) error).status == 429) {
            return value;
        }
        if (value == null || value.trim().isEmpty()) return "Network request failed. Check the URL and connection.";
        return value;
    }

    private boolean isUnauthorized(Exception error) {
        return error instanceof ApiException && ((ApiException) error).status == 401;
    }

    private void messageText(String value) {
        if (message != null) message.setText(value);
    }

    private void applySystemInsets(View view, int baseTop, int baseBottom) {
        view.setOnApplyWindowInsetsListener((target, insets) -> {
            target.setPadding(target.getPaddingLeft(), baseTop + insets.getSystemWindowInsetTop(),
                    target.getPaddingRight(), baseBottom + insets.getSystemWindowInsetBottom());
            return insets;
        });
    }

    private LinearLayout brandBlock() {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        TextView brand = label("ARTEX", 19, TEXT, true);
        brand.setLetterSpacing(0.12f);
        block.addView(brand, matchWrap());
        TextView sub = label("FIELD  /  MOBILE INTELLIGENCE", 9, ORANGE, true);
        sub.setLetterSpacing(0.12f);
        block.addView(sub, matchWrap());
        return block;
    }

    private LinearLayout page() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(BG);
        return layout;
    }

    private LinearLayout card() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(15), dp(16), dp(15));
        layout.setBackground(background(PANEL, 14));
        return layout;
    }

    private EditText input(String hint, boolean secret) {
        EditText edit = new EditText(this);
        edit.setSingleLine(true);
        edit.setTextSize(15);
        edit.setTextColor(TEXT);
        edit.setHintTextColor(MUTED);
        edit.setHint(hint);
        edit.setPadding(dp(15), 0, dp(15), 0);
        edit.setBackground(background(PANEL, 12));
        if (secret) edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return edit;
    }

    private Button button(String text, int background, int foreground) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(foreground);
        button.setTextSize(12);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setMinHeight(dp(42));
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setBackground(this.background(background, 10));
        return button;
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(size);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int statusColor(String status) {
        if ("RUNNING".equals(status)) return GREEN;
        if ("FAILED".equals(status) || "TIMEOUT".equals(status)) return RED;
        return MUTED;
    }

    private int severityColor(String severity) {
        if ("CRITICAL".equals(severity) || "HIGH".equals(severity)) return ORANGE;
        if ("MEDIUM".equals(severity)) return Color.rgb(255, 195, 91);
        return GREEN;
    }

    private void addSpace(LinearLayout parent, int height) {
        View space = new View(this);
        parent.addView(space, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private LinearLayout.LayoutParams wrapWrap() {
        return new LinearLayout.LayoutParams(-2, -2);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static final class ApiException extends Exception {
        final int status;
        ApiException(String message, int status) {
            super(message);
            this.status = status;
        }
    }
}
