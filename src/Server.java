import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

public class Server {

    private static final Map<String,Controller> controllers = new HashMap<>();

    static {
        controllers.put("product", new ProductController());
        controllers.put("employee", new EmployeeController());
    }

    public void initServer(int port) throws Exception{
        ServerSocket serverSocket = new ServerSocket(port);

        while (true) {
            Socket socket = serverSocket.accept();
            handleRequest(socket);

        }
    }


    private void handleRequest(Socket socket) throws Exception{
        BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        String requestLine = reader.readLine();
        System.out.println("Received request: " + requestLine);

        if (requestLine == null || requestLine.isEmpty()) {
            socket.close();
            return;
        }



        String[] requestParts = requestLine.split(" ");
        String methodType = requestParts[0];
        String path = requestParts[1];

        String[] pathParts = path.split("/");

        if (path.equals("/favicon.ico")) {
            sendResponse(socket, "");
            socket.close();
            return;
        }

        if (pathParts.length < 2) {
            System.out.println("Invalid path");
            socket.close();
            return;
        }



        String controllerName = pathParts[1];
        String action = pathParts.length > 2 ? pathParts[2] : "index";

        if (!controllers.containsKey(controllerName)) {
            System.out.println("404 Controller not found: " + controllerName);
            socket.close();
            return;
        }

        String body = null;
        if (methodType.equals("POST") || methodType.equals("PUT")) {
            String line;
            StringBuilder bodyBuilder = new StringBuilder();
            while (!(line = reader.readLine()).isEmpty()) {
                bodyBuilder.append(line).append("\n");
            }
            body = bodyBuilder.toString().trim();
        }
        Controller controller = controllers.get(controllerName);

        try {

            Method method;
            Object response;
            if ("POST".equalsIgnoreCase(methodType) || "PUT".equalsIgnoreCase(methodType)) {
                method = controller.getClass().getMethod(action, String.class);
                response = method.invoke(controller, body);
            }else {
                method = controller.getClass().getMethod(action);
                response = method.invoke(controller);
            }

            sendResponse(socket, response.toString());

        }catch (Exception e) {
            sendResponse(socket, "404 Method Not Found");
        }


    }

    private static void sendResponse(Socket socket, String responseBody) throws IOException {
        String httpResponse = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: text/plain\r\n" +
                "Content-Length: " + responseBody.length() + "\r\n" +
                "\r\n" +
                responseBody;
        socket.getOutputStream().write(httpResponse.getBytes());
        socket.close();
    }
}
