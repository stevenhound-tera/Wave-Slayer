package game;

import game.core.Assets;
import java.awt.image.BufferedImage;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                JFrame frame = new JFrame(Settings.TITLE);
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                GamePanel panel = new GamePanel();
                frame.setContentPane(panel);
                frame.setResizable(false);
                frame.pack();
                frame.setLocationRelativeTo(null);
                BufferedImage icon = Assets.imageAny("ui/icon");
                if (icon != null) frame.setIconImage(icon);
                frame.setVisible(true);
                panel.requestFocusInWindow();
                panel.start();
            }
        });
    }
}
