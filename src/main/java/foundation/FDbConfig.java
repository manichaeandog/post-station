package foundation;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * 从本地文件读取 MySQL 连接参数。口令只保存在配置文件中，不写进源码。
 * 优先使用工作目录下的 config/database.properties，否则使用 classpath 上的同名模板。
 */
public final class FDbConfig {
    public static final String PLACEHOLDER = "CHANGE_ME";
    private static final Path LOCAL_FILE = Path.of("config", "database.properties");

    private final String source;
    private final String host;
    private final int port;
    private final String databaseName;
    private final String user;
    private final String password;

    private FDbConfig(String source, String host, int port, String databaseName, String user, String password) {
        this.source = source;
        this.host = host;
        this.port = port;
        this.databaseName = databaseName;
        this.user = user;
        this.password = password;
    }

    public static FDbConfig load() {
        if (Files.isRegularFile(LOCAL_FILE)) {
            return load(LOCAL_FILE);
        }
        InputStream in = FDbConfig.class.getResourceAsStream("/database.properties");
        if (in == null) {
            throw new FDataAccessException(
                    "找不到数据库配置。请在工作目录提供 " + LOCAL_FILE + "。");
        }
        try (InputStream stream = in) {
            return parse(stream, "classpath:/database.properties");
        } catch (IOException ex) {
            throw new FDataAccessException("无法读取数据库配置：" + ex.getMessage(), ex);
        }
    }

    public static FDbConfig load(Path path) {
        try (InputStream in = Files.newInputStream(path)) {
            return parse(in, path.toString());
        } catch (IOException ex) {
            throw new FDataAccessException("无法读取数据库配置 " + path + "：" + ex.getMessage(), ex);
        }
    }

    public String source() {
        return source;
    }

    public String host() {
        return host;
    }

    public int port() {
        return port;
    }

    public String databaseName() {
        return databaseName;
    }

    public String user() {
        return user;
    }

    String password() {
        return password;
    }

    public boolean credentialsPresent() {
        return filled(user) && filled(password);
    }

    /**
     * JDBC URL 不含用户名和口令，口令只作为连接参数单独传递。
     */
    public String jdbcUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + databaseName
                + "?useUnicode=true"
                + "&characterEncoding=UTF-8"
                + "&useSSL=false"
                + "&allowPublicKeyRetrieval=true"
                + "&serverTimezone=Asia/Shanghai"
                + "&connectTimeout=3000"
                + "&socketTimeout=10000"
                + "&tinyInt1isBit=false";
    }

    public String missingCredentialMessage() {
        return "数据库账号尚未配置，程序没有尝试连接 MySQL。"
                + "请编辑 " + source + "，将 db.user 和 db.password 的 "
                + PLACEHOLDER + " 改成你本机的 MySQL 账号和口令。"
                + "数据库名为 " + databaseName + "（主机 " + host + "，端口 " + port + "）。"
                + "建库脚本是 sql/schema.sql。不要把真实口令写进 Java 源码。";
    }

    String connectionFailureMessage(String driverMessage) {
        return "无法连接 MySQL（" + host + ":" + port + "/" + databaseName + "）。"
                + "请确认 MySQL 已启动、已执行 sql/schema.sql，并且账号口令正确。"
                + "驱动返回：" + driverMessage;
    }

    @Override
    public String toString() {
        return "FDbConfig[" + host + ":" + port + "/" + databaseName + ", user=" + user + "]";
    }

    private static FDbConfig parse(InputStream in, String source) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        String host = required(properties, "db.host", source);
        String portText = required(properties, "db.port", source);
        String databaseName = required(properties, "db.name", source);
        String user = required(properties, "db.user", source);
        String password = required(properties, "db.password", source);
        if (host.indexOf('?') >= 0 || host.indexOf('/') >= 0 || host.indexOf('@') >= 0 || host.indexOf(' ') >= 0) {
            throw new FDataAccessException("db.host 无效：" + host);
        }
        if (!databaseName.matches("[A-Za-z0-9_]+")) {
            throw new FDataAccessException("db.name 只能包含字母、数字和下划线。");
        }
        int port;
        try {
            port = Integer.parseInt(portText.trim());
        } catch (NumberFormatException ex) {
            throw new FDataAccessException("db.port 不是整数：" + portText);
        }
        if (port < 1 || port > 65535) {
            throw new FDataAccessException("db.port 超出范围：" + port);
        }
        return new FDbConfig(source, host.trim(), port, databaseName.trim(), user.trim(), password);
    }

    private static String required(Properties properties, String key, String source) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new FDataAccessException(source + " 缺少 " + key);
        }
        return value;
    }

    private static boolean filled(String value) {
        return value != null && !value.isBlank() && !PLACEHOLDER.equals(value);
    }
}
