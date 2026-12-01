package za.co.djnstira.api;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;

public class DjNstiraApplication {
    public static void main(String[] args) throws IOException {
        Map<String, String> environment = System.getenv();
        int port = Integer.parseInt(environment.getOrDefault("PORT", "8080"));
        String databaseUrl = environment.getOrDefault(
                "DB_URL", "jdbc:h2:file:./data/nstira;AUTO_SERVER=TRUE");
        String username = environment.getOrDefault("DB_USERNAME", "sa");
        String password = environment.getOrDefault("DB_PASSWORD", "");
        String driver = environment.getOrDefault("DB_DRIVER", "org.h2.Driver");
        String adminKey = environment.getOrDefault("ADMIN_KEY", "change-this-admin-key");

        Database database = new Database(databaseUrl, username, password, driver);
        ApiServer server = new ApiServer(new InetSocketAddress(port), database, adminKey);
        Runtime.getRuntime().addShutdownHook(new Thread(server::close));
        server.start();
        System.out.println("DJ NSTIRA API listening on port " + port);
    }
}