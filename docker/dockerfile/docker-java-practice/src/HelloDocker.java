
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.io.OutputStream;

public class HelloDocker {

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create( 
            new InetSocketAddress(8080), 0
        );

        server.createContext("/", exchange -> {

            String response = "Java Docker v3 - Deployment Successful!";

            exchange.sendResponseHeaders(200, response.length());

            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes());
            }
        });

        server.start();

        System.out.println("Java application started on port 8080");
    }
}
