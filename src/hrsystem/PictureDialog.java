package hrsystem;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Name: PictureDialog
 * Purpose: Lets the user choose a picture file, move and zoom it inside a
 * frame, and returns the cropped part as a small JPEG. The file is checked
 * first: only real JPG and PNG images of a sensible size are accepted. The
 * picture is drawn again before it is saved, so hidden data such as the
 * place where a photo was taken is removed.
 *
 * @author Hussain Alaskari
 * @version 6.0
 */
final class PictureDialog extends ModalDialog {

    private static final long serialVersionUID = 1L;

    private static final long MAX_BYTES = 8L * 1024 * 1024;
    private static final int MIN_SIDE = 120;
    private static final int MAX_SIDE = 8000;
    private static final int FRAME = 440;

    private final transient BufferedImage image;
    private final boolean round;
    private final int frameHeight;
    private double zoom = 1;
    private double moveX;
    private double moveY;
    private Point grabbed;
    private final JComponent view;

    private PictureDialog(Component parent, String title, BufferedImage image, boolean round, double ratio) {
        super(SwingUtilities.getWindowAncestor(parent), title, FRAME + 80);
        this.image = image;
        this.round = round;
        this.frameHeight = (int) Math.round(FRAME / ratio);
        view = new JComponent() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                draw(g2, FRAME);
                if (PictureDialog.this.round) {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    Area outside = new Area(new Rectangle2D.Double(0, 0, FRAME, frameHeight));
                    outside.subtract(new Area(new Ellipse2D.Double(0, 0, FRAME, frameHeight)));
                    g2.setColor(new Color(0, 0, 0, 130));
                    g2.fill(outside);
                }
                g2.dispose();
            }
        };
        view.setPreferredSize(new Dimension(FRAME, frameHeight));
        view.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                grabbed = e.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                shift(e.getX() - grabbed.x, e.getY() - grabbed.y);
                grabbed = e.getPoint();
            }
        };
        view.addMouseListener(mouse);
        view.addMouseMotionListener(mouse);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(view, BorderLayout.WEST);
        addRow(holder, 0, 0);
        addRow(UITheme.label("Drag the picture to move it. Use the slider to zoom.", Font.PLAIN, 13,
                UITheme.TEXT_MUTED), 1, 10);
        JSlider slider = new JSlider(100, 400, 100);
        slider.setOpaque(false);
        slider.getAccessibleContext().setAccessibleName("Zoom");
        slider.addChangeListener(e -> {
            zoom = slider.getValue() / 100.0;
            shift(0, 0);
        });
        addRow(slider, 2, 4);
        JButton cancel = UITheme.button("Cancel", UITheme.ButtonStyle.SECONDARY);
        cancel.addActionListener(e -> dispose());
        JButton use = UITheme.button("Use Picture", UITheme.ButtonStyle.PRIMARY);
        use.addActionListener(e -> {
            setConfirmed(true);
            dispose();
        });
        addFooterButton(cancel);
        addFooterButton(use);
    }

    private void shift(int dx, int dy) {
        double scale = base() * zoom;
        double limitX = Math.max(0, (image.getWidth() * scale - FRAME) / 2);
        double limitY = Math.max(0, (image.getHeight() * scale - frameHeight) / 2);
        moveX = Math.max(-limitX, Math.min(limitX, moveX + dx));
        moveY = Math.max(-limitY, Math.min(limitY, moveY + dy));
        view.repaint();
    }

    private double base() {
        return Math.max(FRAME / (double) image.getWidth(), frameHeight / (double) image.getHeight());
    }

    private void draw(Graphics2D g, int width) {
        double k = width / (double) FRAME;
        double scale = base() * zoom * k;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int w = (int) Math.ceil(image.getWidth() * scale);
        int h = (int) Math.ceil(image.getHeight() * scale);
        g.drawImage(image, (int) Math.round((width - w) / 2.0 + moveX * k),
                (int) Math.round((frameHeight * k - h) / 2.0 + moveY * k), w, h, null);
    }

    /**
     * Name: choose
     * Purpose: Runs the whole process: choose a file, check, crop.
     *
     * @param parent parent component
     * @param title dialog title
     * @param round true for a profile picture
     * @param ratio width divided by height
     * @param width width of the saved picture
     * @return the JPEG, or null if cancelled
     */
    static byte[] choose(Component parent, String title, boolean round, double ratio, int width) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Pictures (JPG, PNG)", "jpg", "jpeg", "png"));
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        try {
            BufferedImage image = check(chooser.getSelectedFile());
            PictureDialog d = new PictureDialog(parent, title, image, round, ratio);
            if (!d.open()) {
                return null;
            }
            BufferedImage out = new BufferedImage(width, (int) Math.round(width / ratio), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = out.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, out.getWidth(), out.getHeight());
            d.draw(g, width);
            g.dispose();
            return jpeg(out, 0.85f);
        } catch (IOException | IllegalArgumentException exception) {
            AppDialog.showError(parent, title, exception.getMessage());
            return null;
        }
    }

    /**
     * Name: check
     * Purpose: Reads a picture only after checking its size and real type.
     * The dimensions are read before the picture is loaded, so a very large
     * image cannot fill the memory.
     *
     * @param file the file
     * @return the picture
     * @throws IOException if the file cannot be read
     * @throws IllegalArgumentException if it is not acceptable
     */
    static BufferedImage check(File file) throws IOException {
        if (!file.isFile()) {
            throw new IllegalArgumentException("The file does not exist.");
        }
        if (file.length() > MAX_BYTES) {
            throw new IllegalArgumentException("The picture is larger than 8 MB.");
        }
        try (ImageInputStream in = ImageIO.createImageInputStream(file)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            ImageReader reader = readers.hasNext() ? readers.next() : null;
            String type = reader == null ? "" : reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
            if (!type.equals("jpeg") && !type.equals("jpg") && !type.equals("png")) {
                throw new IllegalArgumentException("Only JPG and PNG pictures can be used.");
            }
            try {
                reader.setInput(in);
                int w = reader.getWidth(0);
                int h = reader.getHeight(0);
                if (Math.min(w, h) < MIN_SIDE || Math.max(w, h) > MAX_SIDE) {
                    throw new IllegalArgumentException("The picture must be between " + MIN_SIDE + " and " + MAX_SIDE
                            + " pixels wide and high. This one is " + w + " x " + h + ".");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    static byte[] jpeg(BufferedImage image, float quality) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (javax.imageio.stream.ImageOutputStream out = ImageIO.createImageOutputStream(bytes)) {
            ImageWriteParam p = writer.getDefaultWriteParam();
            p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            p.setCompressionQuality(quality);
            writer.setOutput(out);
            writer.write(null, new IIOImage(image, null, null), p);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }
}
