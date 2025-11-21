import java.net.*;
import java.io.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class PingPongClient extends JPanel {

    private static final int WIDTH = 800;
    private static final int HEIGHT = 400;
    private static final int PADDLE_WIDTH = 10;
    private static final int PADDLE_HEIGHT = 70;
    private static final int BALL_SIZE = 15;

    private int paddle1Y;
    private int paddle2Y;
    private int ballX;
    private int ballY;
    private int score1;
    private int score2;

    private DatagramSocket clientSocket;

    public PingPongClient(InetAddress serverAddress, int serverPort) {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(new PaddleKeyListener(serverAddress, serverPort));

        try {
            clientSocket = new DatagramSocket();
            enviarMensaje("CONNECT", serverAddress, serverPort);

            esperarInicioJuego();

            new Thread(() -> recibirEstadoJuego()).start(); // Hilo para recibir el estado del juego

        } catch (SocketException e) {
            e.printStackTrace();
        }
    }

    private void enviarMensaje(String mensaje, InetAddress address, int port) {
        try {
            byte[] sendData = mensaje.getBytes();
            DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, address, port);
            clientSocket.send(sendPacket);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void esperarInicioJuego() {
        byte[] receiveData = new byte[1024];
        DatagramPacket receivePacket = new DatagramPacket(receiveData, receiveData.length);

        try {
            clientSocket.receive(receivePacket);
            String mensaje = new String(receivePacket.getData(), 0, receivePacket.getLength());
            if (mensaje.equals("START")) {
                System.out.println("Juego iniciado");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void recibirEstadoJuego() {
        byte[] receiveData = new byte[1024];
        DatagramPacket receivePacket = new DatagramPacket(receiveData, receiveData.length);

        while (true) {
            try {
                clientSocket.receive(receivePacket);
                String gameState = new String(receivePacket.getData(), 0, receivePacket.getLength());
                
                // Comprobar si hay un mensaje de ganador
                if (gameState.startsWith("WINNER:")) {
                    String winnerMessage = gameState.substring(7);
                    JOptionPane.showMessageDialog(this, winnerMessage);
                    break; // Detener el bucle
                }

                String[] components = gameState.split(",");
                paddle1Y = Integer.parseInt(components[0]);
                paddle2Y = Integer.parseInt(components[1]);
                ballX = Integer.parseInt(components[2]);
                ballY = Integer.parseInt(components[3]);
                score1 = Integer.parseInt(components[4]);
                score2 = Integer.parseInt(components[5]);

                repaint();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }


    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        g.setColor(Color.WHITE);

        // Dibujar las raquetas
        g.setColor(Color.RED);
        g.fillRect(10, paddle1Y, PADDLE_WIDTH, PADDLE_HEIGHT);
        g.setColor(Color.BLUE);
        g.fillRect(WIDTH - 20, paddle2Y, PADDLE_WIDTH, PADDLE_HEIGHT);

        // Dibujar la pelota
        g.setColor(Color.ORANGE);
        g.fillOval(ballX, ballY, BALL_SIZE, BALL_SIZE);

        // Mostrar el marcador
        g.setFont(new Font("Arial", Font.BOLD, 30));
        g.drawString("Gheison: " + score1, 50, 30);
        g.drawString("Victor: " + score2, WIDTH - 200, 30);
    }

    private class PaddleKeyListener extends KeyAdapter {
        private final InetAddress serverAddress;
        private final int serverPort;

        public PaddleKeyListener(InetAddress serverAddress, int serverPort) {
            this.serverAddress = serverAddress;
            this.serverPort = serverPort;
        }

        @Override
        public void keyPressed(KeyEvent e) {
            int key = e.getKeyCode();

            if (key == KeyEvent.VK_UP) {
                enviarMensaje("UP", serverAddress, serverPort);
            } else if (key == KeyEvent.VK_DOWN) {
                enviarMensaje("DOWN", serverAddress, serverPort);
            }
        }
    }

    public static void main(String[] args) {
        try {
            InetAddress serverAddress = InetAddress.getByName("192.168.101.5");
            int serverPort = 7070;

            JFrame frame = new JFrame("Ping Pong Client");
            PingPongClient clientPanel = new PingPongClient(serverAddress, serverPort);
            frame.add(clientPanel);
            frame.pack();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setVisible(true);
        } catch (UnknownHostException e) {
            e.printStackTrace();
        }
    }
}