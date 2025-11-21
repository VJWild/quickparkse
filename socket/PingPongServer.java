import java.net.*;
import java.io.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class PingPongServer extends JPanel {

    private static final int WIDTH = 800;
    private static final int HEIGHT = 400;
    private static final int PADDLE_WIDTH = 10;
    private static final int PADDLE_HEIGHT = 70;
    private static final int BALL_SIZE = 15;

    private int ballSpeedX = 4; // Velocidad horizontal de la pelota
    private int ballSpeedY = 4; // Velocidad vertical de la pelota

    private int paddle1Y = HEIGHT / 2 - PADDLE_HEIGHT / 2;
    private int paddle2Y = HEIGHT / 2 - PADDLE_HEIGHT / 2;
    private int ballX = WIDTH / 2 - BALL_SIZE / 2;
    private int ballY = HEIGHT / 2 - BALL_SIZE / 2;

    private int ballXDir = ballSpeedX;
    private int ballYDir = ballSpeedY;

    private DatagramSocket serverSocket;
    private InetAddress clientAddress;
    private int clientPort;

    private int score1 = 0; // Puntos del jugador 1
    private int score2 = 0; // Puntos del jugador 2

    public PingPongServer() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(new PaddleKeyListener());

        try {
            serverSocket = new DatagramSocket(7070);
            System.out.println("Servidor esperando conexiones en el puerto 7070...");
            esperarConexionCliente();

            Timer timer = new Timer(16, e -> {
                actualizarJuego();
                repaint();
                enviarEstadoJuego();
            });
            timer.start();

            new Thread(this::recibirMovimientoRaqueta).start(); // Hilo para recibir movimientos

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void esperarConexionCliente() {
        byte[] receiveData = new byte[1024];
        DatagramPacket receivePacket = new DatagramPacket(receiveData, receiveData.length);

        try {
            serverSocket.receive(receivePacket);
            clientAddress = receivePacket.getAddress();
            clientPort = receivePacket.getPort();

            System.out.println("Nuevo cliente conectado: " + clientAddress + ":" + clientPort);

            enviarMensaje("START");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void actualizarJuego() {
        // Movimiento de la pelota
        ballX += ballXDir;
        ballY += ballYDir;

        // Detección de colisión con los bordes
        if (ballY <= 0 || ballY >= HEIGHT - BALL_SIZE) {
            ballYDir = -ballYDir;
        }

        // Detección de colisión con las raquetas
        if (ballX <= 20 && ballY >= paddle1Y && ballY <= paddle1Y + PADDLE_HEIGHT) {
            ballXDir = -ballXDir;
        } else if (ballX >= WIDTH - 30 && ballY >= paddle2Y && ballY <= paddle2Y + PADDLE_HEIGHT) {
            ballXDir = -ballXDir;
        }

        // Reinicio de posición si la pelota sale de los límites
        if (ballX <= 0) {
            score2++; // Incrementar puntos del jugador 2
            resetBall(); // Reiniciar la pelota
        } else if (ballX >= WIDTH - BALL_SIZE) {
            score1++; // Incrementar puntos del jugador 1
            resetBall(); // Reiniciar la pelota
        }

        // Comprobar si hay un ganador
        if (score1 >= 5 || score2 >= 5) {
            String winner = score1 >= 5 ? "GOAT 1 gana!" : "GOAT 2 gana!";
            enviarMensaje("WINNER:" + winner);
            
            // Mostrar el mensaje en el servidor
            JOptionPane.showMessageDialog(this, winner);
            
            // Pausar el juego en el servidor
            try {
                Thread.sleep(3000); // Pausa de 3 segundos
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            resetScores(); // Reiniciar puntajes
        }
    }

    private void resetBall() {
        ballX = WIDTH / 2 - BALL_SIZE / 2;
        ballY = HEIGHT / 2 - BALL_SIZE / 2;
        ballXDir = ballSpeedX; // Reiniciar dirección de la pelota
        ballYDir = ballSpeedY;
    }

    private void resetScores() {
        score1 = 0;
        score2 = 0;
    }

    private void enviarEstadoJuego() {
        String estado = paddle1Y + "," + paddle2Y + "," + ballX + "," + ballY + "," + score1 + "," + score2;
        enviarMensaje(estado);
    }

    private void enviarMensaje(String mensaje) {
        try {
            byte[] sendData = mensaje.getBytes();
            DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, clientAddress, clientPort);
            serverSocket.send(sendPacket);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void recibirMovimientoRaqueta() {
        byte[] receiveData = new byte[1024];
        DatagramPacket receivePacket = new DatagramPacket(receiveData, receiveData.length);

        while (true) {
            try {
                serverSocket.receive(receivePacket);
                String movimiento = new String(receivePacket.getData(), 0, receivePacket.getLength());

                if (movimiento.equals("UP") && paddle2Y > 0) {
                    paddle2Y -= 10; // Movimiento más fluido
                } else if (movimiento.equals("DOWN") && paddle2Y < HEIGHT - PADDLE_HEIGHT) {
                    paddle2Y += 10; // Movimiento más fluido
                }

            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    @Override
        protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // Fondo del juego
        g.setColor(Color.DARK_GRAY);
        g.fillRect(0, 0, WIDTH, HEIGHT);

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
        @Override
        public void keyPressed(KeyEvent e) {
            int key = e.getKeyCode();

            if (key == KeyEvent.VK_W && paddle1Y > 0) {
                paddle1Y -= 10; 
            } else if (key == KeyEvent.VK_S && paddle1Y < HEIGHT - PADDLE_HEIGHT) {
                paddle1Y += 10; 
            }
        }
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("Ping Pong Server");
        PingPongServer serverPanel = new PingPongServer();
        frame.add(serverPanel);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
    }
}