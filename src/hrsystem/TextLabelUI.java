package hrsystem;

import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.beans.PropertyChangeEvent;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.plaf.metal.MetalLabelUI;
import javax.swing.text.BadLocationException;
import javax.swing.text.Position;
import javax.swing.text.View;

/**
 * Name: TextLabelUI
 * Purpose: Draws every label of the program. It shows the text in the
 * chosen language (see Lang) and paints the words the user highlighted with
 * the mouse (see TextHighlighter). Swing creates it through createUI.
 *
 * @author Hussain Alaskari
 * @version 7.0
 */
public final class TextLabelUI extends MetalLabelUI {

    private static final TextLabelUI SHARED = new TextLabelUI();

    /**
     * Name: createUI
     * Purpose: Called by Swing for each new label.
     *
     * @param c the label
     * @return the shared painter
     */
    public static ComponentUI createUI(JComponent c) {
        return SHARED;
    }

    @Override
    protected String layoutCL(JLabel label, FontMetrics fm, String text, Icon icon, Rectangle view, Rectangle iconR,
            Rectangle textR) {
        return SwingUtilities.layoutCompoundLabel(label, fm, Lang.tr(text), icon, label.getVerticalAlignment(),
                side(label.getHorizontalAlignment()), label.getVerticalTextPosition(),
                label.getHorizontalTextPosition(), view, iconR, textR, label.getIconTextGap());
    }

    /** In Arabic a text fixed to the left starts at the right. */
    static int side(int alignment) {
        if (Lang.isArabic()) {
            return alignment == SwingConstants.LEFT ? SwingConstants.RIGHT
                    : alignment == SwingConstants.RIGHT ? SwingConstants.LEFT : alignment;
        }
        return alignment;
    }

    @Override
    protected void installComponents(JLabel label) {
        BasicHTML.updateRenderer(label, Lang.tr(label.getText()));
        label.setInheritsPopupMenu(true);
    }

    @Override
    public void propertyChange(PropertyChangeEvent e) {
        super.propertyChange(e);
        String name = e.getPropertyName();
        // Swing builds the HTML view again from the English text on these changes
        // (and on "graphicsConfiguration" when the label joins a window on Java 9+)
        if (Lang.isArabic() && e.getSource() instanceof JLabel && ("text".equals(name) || "font".equals(name)
                || "foreground".equals(name) || "graphicsConfiguration".equals(name))) {
            JLabel label = (JLabel) e.getSource();
            if (BasicHTML.isHTMLString(label.getText())) {
                BasicHTML.updateRenderer(label, Lang.tr(label.getText()));
            }
        }
    }

    @Override
    public void paint(Graphics g, JComponent c) {
        JLabel label = (JLabel) c;
        if (TextHighlighter.isOn(label)) {
            Shape area = area(label, TextHighlighter.getStart(), TextHighlighter.getEnd());
            if (area != null) {
                g.setColor(ColorMath.mix(UITheme.LINK, UITheme.SURFACE, 0.65));
                ((Graphics2D) g).fill(area);
            }
        }
        super.paint(g, c);
    }

    // ---- Places of the letters, used for highlighting ------------------------------

    /** Returns the shown text of a label and sets the area it is drawn in. */
    private static String place(JLabel label, Rectangle textR) {
        Insets in = label.getInsets();
        Rectangle view = new Rectangle(in.left, in.top, label.getWidth() - in.left - in.right,
                label.getHeight() - in.top - in.bottom);
        return SHARED.layoutCL(label, label.getFontMetrics(label.getFont()), label.getText(), label.getIcon(), view,
                new Rectangle(), textR);
    }

    private static View htmlView(JLabel label) {
        return (View) label.getClientProperty(BasicHTML.propertyKey);
    }

    /** The whole text the user sees on a label. */
    static String shownText(JLabel label) {
        View view = htmlView(label);
        if (view == null) {
            String text = Lang.tr(label.getText());
            return text == null ? "" : text;
        }
        try {
            return view.getDocument().getText(0, view.getDocument().getLength());
        } catch (BadLocationException e) {
            return "";
        }
    }

    /** The position of the letter at a point. */
    static int letterAt(JLabel label, int x, int y) {
        Rectangle r = new Rectangle();
        String text = place(label, r);
        View view = htmlView(label);
        if (view != null) {
            return Math.max(0, view.viewToModel(x, y, r, new Position.Bias[1]));
        }
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return layout(label, text).hitTestChar(x - r.x, y - r.y).getInsertionIndex();
    }

    private static TextLayout layout(JLabel label, String text) {
        return new TextLayout(text, label.getFont(), label.getFontMetrics(label.getFont()).getFontRenderContext());
    }

    private static Shape area(JLabel label, int start, int end) {
        Rectangle r = new Rectangle();
        String text = place(label, r);
        View view = htmlView(label);
        if (view != null) {
            try {
                return view.modelToView(start, Position.Bias.Forward, end, Position.Bias.Backward, r);
            } catch (BadLocationException e) {
                return null;
            }
        }
        if (text == null || text.isEmpty()) {
            return null;
        }
        int last = Math.min(end, text.length());
        Shape letters = layout(label, text).getLogicalHighlightShape(Math.min(start, last), last);
        int ascent = label.getFontMetrics(label.getFont()).getAscent();
        return AffineTransform.getTranslateInstance(r.x, r.y + ascent).createTransformedShape(letters);
    }
}
