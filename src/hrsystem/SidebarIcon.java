package hrsystem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.Icon;

/**
 * Name: SidebarIcon
 * Purpose: Application-domain class that draws the simple line icons
 * used across the program (sidebar, buttons, fields and dialogs).
 * Icons are drawn with Java 2D, so no image files are needed and they
 * stay sharp at any size. Each icon is designed on a 24 x 24 grid and
 * scaled to the requested size.
 *
 * @author Hussain Alaskari
 * @version 2.0
 */
public class SidebarIcon implements Icon {

    /** Four-square dashboard icon. */
    public static final int DASHBOARD = 1;
    /** Single person icon (Employees). */
    public static final int EMPLOYEES = 2;
    /** Office building icon (Departments). */
    public static final int DEPARTMENTS = 3;
    /** Clipboard list icon (Payroll Report). */
    public static final int PAYROLL = 4;
    /** Log-out arrow icon. */
    public static final int LOGOUT = 5;
    /** Power icon (Exit). */
    public static final int EXIT = 6;
    /** Plus icon. */
    public static final int PLUS = 7;
    /** Pencil icon (Edit). */
    public static final int EDIT = 8;
    /** Bin icon (Delete). */
    public static final int TRASH = 9;
    /** Left arrow icon (Back). */
    public static final int ARROW_LEFT = 10;
    /** Two people icon (department / staff). */
    public static final int USERS = 11;
    /** Circled tick icon (success). */
    public static final int CHECK = 12;
    /** Cross icon (close). */
    public static final int CLOSE = 13;
    /** Circled exclamation icon (error). */
    public static final int ALERT = 14;
    /** Magnifying glass icon (search). */
    public static final int SEARCH = 15;
    /** Padlock icon (password). */
    public static final int LOCK = 16;
    /** Person inside a circle (account). */
    public static final int USER_CIRCLE = 17;
    /** Circular arrow icon (clean start). */
    public static final int REFRESH = 18;
    /** Document icon (report file). */
    public static final int FILE = 19;
    /** Star icon (department head). */
    public static final int STAR = 20;
    /** Bulleted list icon (staff list). */
    public static final int LIST = 21;
    /** Map pin icon (location). */
    public static final int PIN = 22;

    /** Notification bell. */
    public static final int BELL = 23;
    /** Envelope (letters). */
    public static final int ENVELOPE = 24;
    /** Car (fleet). */
    public static final int CAR = 25;
    /** Calendar (leave). */
    public static final int CALENDAR = 26;
    /** Clock (attendance). */
    public static final int CLOCK = 27;
    /** Speech bubble (complaints). */
    public static final int CHAT = 28;
    /** Open book (policies). */
    public static final int BOOK = 29;
    /** Shield (audit and security). */
    public static final int SHIELD = 30;
    /** Sliders (settings). */
    public static final int GEAR = 31;
    /** Storage cylinder (backups). */
    public static final int DATABASE = 32;
    /** Eye (preview). */
    public static final int EYE = 33;

    /** Three lines (show or hide the menu). */
    public static final int MENU = 34;
    /** Award ribbon (recognition). */
    public static final int AWARD = 35;
    /** Megaphone (news). */
    public static final int NEWS = 36;
    /** Light bulb (ideas). */
    public static final int IDEA = 37;
    /** Camera (pictures). */
    public static final int CAMERA = 38;

    /** Which icon to draw. */
    private final int type;
    /** Line colour. */
    private final Color color;
    /** Width and height in pixels. */
    private final int size;

    /**
     * Name: SidebarIcon Constructor
     * Purpose: Creates a 22 pixel icon.
     *
     * @param type icon type constant
     * @param color line colour
     */
    public SidebarIcon(int type, Color color) {
        this(type, color, 22);
    }

    /**
     * Name: SidebarIcon Constructor
     * Purpose: Creates an icon of any size.
     *
     * @param type icon type constant
     * @param color line colour
     * @param size width and height in pixels
     * @throws NullPointerException if color is null
     */
    public SidebarIcon(int type, Color color, int size) {
        if (color == null) {
            throw new NullPointerException("Icon colour cannot be null.");
        }
        this.type = type;
        this.color = color;
        this.size = size;
    }

    /**
     * Name: of
     * Purpose: Convenience factory method.
     *
     * @param type icon type constant
     * @param color line colour
     * @param size size in pixels
     * @return the icon
     */
    public static SidebarIcon of(int type, Color color, int size) {
        return new SidebarIcon(type, color, size);
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                RenderingHints.VALUE_STROKE_PURE);
        g.translate(x, y);
        double scale = size / 24.0;
        g.scale(scale, scale);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        draw(g);
        g.dispose();
    }

    /**
     * Name: draw
     * Purpose: Draws the chosen icon on a 24 x 24 grid.
     *
     * @param g graphics already translated and scaled
     */
    private void draw(Graphics2D g) {
        switch (type) {
            case DASHBOARD:
                g.drawRoundRect(3, 3, 7, 7, 2, 2);
                g.drawRoundRect(14, 3, 7, 7, 2, 2);
                g.drawRoundRect(3, 14, 7, 7, 2, 2);
                g.drawRoundRect(14, 14, 7, 7, 2, 2);
                break;
            case EMPLOYEES:
                g.drawOval(8, 3, 8, 8);
                g.drawArc(4, 14, 16, 14, 0, 180);
                break;
            case DEPARTMENTS:
                g.drawRoundRect(5, 2, 14, 20, 2, 2);
                for (int row = 0; row < 3; row++) {
                    for (int col = 0; col < 3; col++) {
                        g.fillRect(8 + col * 3, 5 + row * 3, 1, 1);
                    }
                }
                g.drawRect(10, 16, 4, 6);
                break;
            case PAYROLL:
                g.drawRoundRect(5, 4, 14, 18, 3, 3);
                g.drawRoundRect(9, 2, 6, 4, 2, 2);
                g.drawLine(8, 11, 9, 11);
                g.drawLine(12, 11, 16, 11);
                g.drawLine(8, 16, 9, 16);
                g.drawLine(12, 16, 16, 16);
                break;
            case LOGOUT:
                g.drawLine(9, 3, 5, 3);
                g.drawLine(5, 3, 5, 21);
                g.drawLine(5, 21, 9, 21);
                g.drawLine(10, 12, 21, 12);
                g.drawLine(17, 8, 21, 12);
                g.drawLine(17, 16, 21, 12);
                break;
            case EXIT:
                g.drawLine(12, 3, 12, 11);
                g.drawArc(4, 5, 16, 16, 125, 290);
                break;
            case PLUS:
                g.drawLine(12, 5, 12, 19);
                g.drawLine(5, 12, 19, 12);
                break;
            case EDIT:
                Path2D pencil = new Path2D.Double();
                pencil.moveTo(4, 20);
                pencil.lineTo(5, 15);
                pencil.lineTo(16, 4);
                pencil.lineTo(20, 8);
                pencil.lineTo(9, 19);
                pencil.closePath();
                g.draw(pencil);
                g.drawLine(13, 7, 17, 11);
                break;
            case TRASH:
                g.drawLine(4, 6, 20, 6);
                g.drawLine(9, 6, 9, 3);
                g.drawLine(9, 3, 15, 3);
                g.drawLine(15, 3, 15, 6);
                g.drawRoundRect(6, 6, 12, 15, 2, 2);
                g.drawLine(10, 10, 10, 17);
                g.drawLine(14, 10, 14, 17);
                break;
            case ARROW_LEFT:
                g.drawLine(19, 12, 5, 12);
                g.drawLine(11, 6, 5, 12);
                g.drawLine(11, 18, 5, 12);
                break;
            case USERS:
                g.drawOval(5, 4, 7, 7);
                g.drawArc(2, 14, 13, 12, 0, 180);
                g.drawArc(13, 5, 6, 6, -90, 180);
                g.drawArc(14, 14, 8, 10, 0, 90);
                break;
            case CHECK:
                g.drawOval(3, 3, 18, 18);
                g.drawLine(8, 12, 11, 15);
                g.drawLine(11, 15, 16, 9);
                break;
            case CLOSE:
                g.drawLine(6, 6, 18, 18);
                g.drawLine(18, 6, 6, 18);
                break;
            case ALERT:
                g.drawOval(3, 3, 18, 18);
                g.drawLine(12, 7, 12, 13);
                g.fillOval(11, 16, 2, 2);
                break;
            case SEARCH:
                g.drawOval(4, 4, 12, 12);
                g.drawLine(15, 15, 20, 20);
                break;
            case LOCK:
                g.drawRoundRect(5, 10, 14, 11, 3, 3);
                g.drawArc(8, 3, 8, 12, 0, 180);
                g.drawLine(8, 9, 8, 10);
                g.drawLine(16, 9, 16, 10);
                break;
            case USER_CIRCLE:
                g.drawOval(2, 2, 20, 20);
                g.drawOval(9, 6, 6, 6);
                g.drawArc(6, 14, 12, 10, 20, 140);
                break;
            case REFRESH:
                g.drawArc(4, 4, 16, 16, 60, 270);
                g.drawLine(17, 2, 17, 7);
                g.drawLine(17, 7, 12, 7);
                break;
            case FILE:
                Path2D file = new Path2D.Double();
                file.moveTo(6, 2);
                file.lineTo(14, 2);
                file.lineTo(19, 7);
                file.lineTo(19, 22);
                file.lineTo(6, 22);
                file.closePath();
                g.draw(file);
                g.drawLine(14, 2, 14, 7);
                g.drawLine(14, 7, 19, 7);
                g.drawLine(9, 12, 16, 12);
                g.drawLine(9, 16, 16, 16);
                break;
            case STAR:
                Path2D star = new Path2D.Double();
                for (int i = 0; i < 10; i++) {
                    double angle = Math.PI / 2 + i * Math.PI / 5;
                    double radius = i % 2 == 0 ? 9.5 : 4.2;
                    double px = 12 - radius * Math.cos(angle);
                    double py = 12.5 - radius * Math.sin(angle);
                    if (i == 0) {
                        star.moveTo(px, py);
                    } else {
                        star.lineTo(px, py);
                    }
                }
                star.closePath();
                g.fill(star);
                break;
            case LIST:
                g.fillOval(4, 5, 3, 3);
                g.fillOval(4, 11, 3, 3);
                g.fillOval(4, 17, 3, 3);
                g.drawLine(10, 6, 20, 6);
                g.drawLine(10, 12, 20, 12);
                g.drawLine(10, 18, 20, 18);
                break;
            case MENU:
                g.drawLine(4, 6, 20, 6);
                g.drawLine(4, 12, 20, 12);
                g.drawLine(4, 18, 20, 18);
                break;
            case AWARD:
                g.drawOval(6, 2, 12, 12);
                g.drawLine(9, 13, 7, 22);
                g.drawLine(7, 22, 12, 19);
                g.drawLine(12, 19, 17, 22);
                g.drawLine(17, 22, 15, 13);
                break;
            case NEWS:
                g.drawLine(4, 9, 4, 14);
                g.drawLine(4, 9, 18, 4);
                g.drawLine(4, 14, 18, 19);
                g.drawLine(18, 4, 18, 19);
                g.drawLine(8, 15, 9, 20);
                g.drawLine(9, 20, 12, 20);
                break;
            case IDEA:
                g.drawArc(6, 2, 12, 13, -50, 280);
                g.drawLine(9, 14, 9, 17);
                g.drawLine(15, 14, 15, 17);
                g.drawLine(9, 17, 15, 17);
                g.drawLine(10, 21, 14, 21);
                break;
            case CAMERA:
                g.drawRoundRect(2, 7, 20, 13, 4, 4);
                g.drawLine(8, 7, 10, 4);
                g.drawLine(10, 4, 14, 4);
                g.drawLine(14, 4, 16, 7);
                g.drawOval(8, 9, 8, 8);
                break;
            case BELL:
                g.drawArc(6, 4, 12, 14, 0, 180);
                g.drawLine(6, 11, 6, 16);
                g.drawLine(18, 11, 18, 16);
                g.drawLine(4, 17, 20, 17);
                g.drawArc(10, 17, 4, 4, 180, 180);
                break;
            case ENVELOPE:
                g.drawRoundRect(3, 5, 18, 14, 3, 3);
                g.drawLine(4, 7, 12, 13);
                g.drawLine(20, 7, 12, 13);
                break;
            case CAR:
                g.drawRoundRect(2, 11, 20, 6, 3, 3);
                g.drawLine(5, 11, 8, 6);
                g.drawLine(8, 6, 16, 6);
                g.drawLine(16, 6, 19, 11);
                g.fillOval(5, 15, 4, 4);
                g.fillOval(15, 15, 4, 4);
                break;
            case CALENDAR:
                g.drawRoundRect(3, 5, 18, 16, 3, 3);
                g.drawLine(3, 10, 21, 10);
                g.drawLine(8, 3, 8, 6);
                g.drawLine(16, 3, 16, 6);
                g.fillRect(7, 13, 2, 2);
                g.fillRect(11, 13, 2, 2);
                g.fillRect(15, 13, 2, 2);
                break;
            case CLOCK:
                g.drawOval(3, 3, 18, 18);
                g.drawLine(12, 7, 12, 12);
                g.drawLine(12, 12, 16, 14);
                break;
            case CHAT:
                g.drawRoundRect(3, 4, 18, 13, 5, 5);
                g.drawLine(8, 17, 8, 21);
                g.drawLine(8, 21, 13, 17);
                break;
            case BOOK:
                g.drawRect(3, 5, 9, 14);
                g.drawRect(12, 5, 9, 14);
                g.drawLine(6, 9, 9, 9);
                g.drawLine(15, 9, 18, 9);
                break;
            case SHIELD:
                Path2D shield = new Path2D.Double();
                shield.moveTo(12, 2);
                shield.lineTo(20, 5);
                shield.lineTo(20, 11);
                shield.quadTo(19, 18, 12, 22);
                shield.quadTo(5, 18, 4, 11);
                shield.lineTo(4, 5);
                shield.closePath();
                g.draw(shield);
                g.drawLine(8, 12, 11, 15);
                g.drawLine(11, 15, 16, 9);
                break;
            case GEAR:
                g.drawLine(3, 6, 21, 6);
                g.drawLine(3, 12, 21, 12);
                g.drawLine(3, 18, 21, 18);
                g.fillOval(13, 4, 5, 5);
                g.fillOval(6, 10, 5, 5);
                g.fillOval(13, 16, 5, 5);
                break;
            case DATABASE:
                g.drawOval(4, 2, 16, 6);
                g.drawLine(4, 5, 4, 19);
                g.drawLine(20, 5, 20, 19);
                g.drawArc(4, 9, 16, 6, 180, 180);
                g.drawArc(4, 16, 16, 6, 180, 180);
                break;
            case EYE:
                g.drawArc(2, 5, 20, 16, 25, 130);
                g.drawArc(2, 3, 20, 16, 205, 130);
                g.drawOval(9, 9, 6, 6);
                break;
            case PIN:
                g.drawArc(5, 2, 14, 14, -30, 240);
                g.drawLine(6, 13, 12, 21);
                g.drawLine(18, 13, 12, 21);
                g.drawOval(10, 7, 4, 4);
                break;
            default:
                break;
        }
    }
}
