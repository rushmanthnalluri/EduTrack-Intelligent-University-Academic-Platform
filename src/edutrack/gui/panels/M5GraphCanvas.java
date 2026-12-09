package edutrack.gui.panels;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.HashMap;
import java.util.Map;

import javax.swing.JComponent;

import edutrack.gui.GuiTheme;
import edutrack.modules.M5Graph;

public class M5GraphCanvas extends JComponent {

    private static final int NODE_R = 19;

    private static final Color[] SLOT_COLORS = {
        new Color(0x2563EB), // Slot 1: Vibrant Blue
        new Color(0x0D9488), // Slot 2: Teal
        new Color(0xD97706), // Slot 3: Amber
        new Color(0x9333EA), // Slot 4: Purple
        new Color(0xEC4899), // Slot 5: Pink
        new Color(0x65A30D), // Slot 6: Lime
        new Color(0xDC2626), // Slot 7: Red
        new Color(0x0284C7), // Slot 8: Sky Blue
        new Color(0x4F46E5), // Slot 9: Indigo
        new Color(0xC026D3), // Slot 10: Fuchsia
        new Color(0xCA8A04), // Slot 11: Yellow-Gold
        new Color(0x10B981), // Slot 12: Emerald
        new Color(0xEA580C)  // Slot 13: Orange-Red
    };

    private static final Map<String, Color> DEPT_COLORS = new HashMap<>();
    static {
        DEPT_COLORS.put("CS", new Color(0x1E40AF)); // Deep Royal Blue
        DEPT_COLORS.put("MA", new Color(0x047857)); // Deep Emerald
        DEPT_COLORS.put("PH", new Color(0x6D28D9)); // Deep Violet
        DEPT_COLORS.put("CH", new Color(0x0E7490)); // Deep Cyan
        DEPT_COLORS.put("EE", new Color(0xC2410C)); // Dark Orange
        DEPT_COLORS.put("HS", new Color(0xBE123C)); // Rose/Crimson
        DEPT_COLORS.put("MG", new Color(0x475569)); // Slate
    }

    private M5Graph graph;
    private int[] layoutOrder = new int[0];
    private double[] xs;
    private double[] ys;
    private boolean[] cover;
    private int[] slotOf;
    private int slotCount;

    public M5GraphCanvas() {
        xs = new double[64];
        ys = new double[64];
        setPreferredSize(new Dimension(560, 560));
        setOpaque(true);
        setBackground(GuiTheme.CARD_BG);
        setToolTipText("conflict graph");
    }

    public void setGraph(M5Graph g) {
        this.graph = g;
        this.cover = null;
        this.slotOf = null;
        this.slotCount = 0;
        if (g != null) {
            if (g.n > xs.length) {
                xs = new double[g.n];
                ys = new double[g.n];
            }
            int[] byDegree = g.degreeOrder();
            Integer[] withDept = new Integer[g.n];
            for (int i = 0; i < g.n; i++) {
                withDept[i] = byDegree[i];
            }
            java.util.Arrays.sort(withDept, (a, b) -> {
                int byDept = deptOf(g.label(a)).compareTo(deptOf(g.label(b)));
                return byDept != 0 ? byDept : Integer.compare(g.degree(b), g.degree(a));
            });
            layoutOrder = new int[g.n];
            for (int i = 0; i < g.n; i++) {
                layoutOrder[i] = withDept[i];
            }
        } else {
            layoutOrder = new int[0];
        }
        repaint();
    }

    public void setCover(boolean[] cover) {
        this.cover = cover;
        repaint();
    }

    public void setSchedule(int[] slotOf, int slotCount) {
        this.slotOf = slotOf;
        this.slotCount = slotCount;
        repaint();
    }

    public void clearDecorations() {
        this.cover = null;
        this.slotOf = null;
        this.slotCount = 0;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        // JComponent subclasses have no UI delegate, so the background is never
        // filled automatically — fill it explicitly or stale pixels bleed through.
        g2.setColor(getBackground());
        g2.fillRect(0, 0, getWidth(), getHeight());
        if (graph == null || graph.n == 0) {
            g2.setColor(GuiTheme.MUTED);
            g2.setFont(GuiTheme.BODY);
            g2.drawString("No conflict graph loaded.", 20, 30);
            g2.dispose();
            return;
        }
        layoutNodes();

        g2.setStroke(new BasicStroke(1.1f));
        for (int u = 0; u < graph.n; u++) {
            for (int v = u + 1; v < graph.n; v++) {
                if (graph.hasEdge(u, v)) {
                    if (slotOf != null && (slotOf[u] < 0 || slotOf[v] < 0)) {
                        g2.setColor(new Color(0xEEF2F6)); // Dim conflict edges involving unscheduled courses
                    } else {
                        g2.setColor(new Color(0xC3CAD8)); // Normal conflict edge
                    }
                    g2.draw(new Line2D.Double(xs[u], ys[u], xs[v], ys[v]));
                }
            }
        }

        for (int pos = 0; pos < graph.n; pos++) {
            int v = layoutOrder[pos];
            double x = xs[v];
            double y = ys[v];
            boolean isScheduled = (slotOf != null && slotOf[v] >= 0);
            boolean isUnscheduled = (slotOf != null && slotOf[v] < 0);

            if (cover != null && cover[v]) {
                g2.setColor(GuiTheme.HIGHLIGHT);
                g2.fill(new Ellipse2D.Double(x - NODE_R - 6, y - NODE_R - 6,
                        2.0 * (NODE_R + 6), 2.0 * (NODE_R + 6)));
                g2.setColor(new Color(0xB45309));
                g2.setStroke(new BasicStroke(1.6f));
                g2.draw(new Ellipse2D.Double(x - NODE_R - 6, y - NODE_R - 6,
                        2.0 * (NODE_R + 6), 2.0 * (NODE_R + 6)));
            }

            if (isUnscheduled) {
                // Dimmed inactive style for courses not part of current exam solve subset
                g2.setColor(new Color(0xEEF2F6));
                g2.fill(new Ellipse2D.Double(x - NODE_R, y - NODE_R, 2.0 * NODE_R, 2.0 * NODE_R));
                g2.setColor(new Color(0xCBD5E1));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new Ellipse2D.Double(x - NODE_R, y - NODE_R, 2.0 * NODE_R, 2.0 * NODE_R));

                g2.setColor(new Color(0x94A3B8));
                g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                FontMetrics fm = g2.getFontMetrics();
                String code = graph.label(v);
                g2.drawString(code, (float) (x - fm.stringWidth(code) / 2.0), (float) (y + 3.5));
            } else {
                Color fill = nodeColor(v);
                g2.setColor(fill);
                g2.fill(new Ellipse2D.Double(x - NODE_R, y - NODE_R, 2.0 * NODE_R, 2.0 * NODE_R));
                g2.setColor(fill.darker());
                g2.setStroke(new BasicStroke(1.4f));
                g2.draw(new Ellipse2D.Double(x - NODE_R, y - NODE_R, 2.0 * NODE_R, 2.0 * NODE_R));

                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                FontMetrics fm = g2.getFontMetrics();
                String code = graph.label(v);
                g2.drawString(code, (float) (x - fm.stringWidth(code) / 2.0), (float) (y + 3.5));
            }

            if (isScheduled) {
                String tag = "S" + (slotOf[v] + 1);
                Color slotCol = SLOT_COLORS[slotOf[v] % SLOT_COLORS.length];
                g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                FontMetrics fm2 = g2.getFontMetrics();
                double dx = x - (getWidth() / 2.0);
                double dy = y - (getHeight() / 2.0);
                double dist = Math.hypot(dx, dy);
                double dirX = dist > 0 ? dx / dist : 0;
                double dirY = dist > 0 ? dy / dist : 1;
                double tagDist = NODE_R + 12;
                double tagX = x + dirX * tagDist;
                double tagY = y + dirY * tagDist;

                int tagW = fm2.stringWidth(tag) + 8;
                int tagH = 14;
                g2.setColor(Color.WHITE);
                g2.fillRoundRect((int) (tagX - tagW / 2.0), (int) (tagY - tagH / 2.0), tagW, tagH, 6, 6);
                g2.setColor(slotCol);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect((int) (tagX - tagW / 2.0), (int) (tagY - tagH / 2.0), tagW, tagH, 6, 6);
                g2.drawString(tag, (float) (tagX - fm2.stringWidth(tag) / 2.0),
                        (float) (tagY + fm2.getAscent() / 2.0 - 2));
            }
        }
        g2.dispose();
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        if (graph == null) {
            return null;
        }
        layoutNodes();
        for (int v = 0; v < graph.n; v++) {
            double dx = e.getX() - xs[v];
            double dy = e.getY() - ys[v];
            if (dx * dx + dy * dy <= NODE_R * NODE_R) {
                StringBuilder tip = new StringBuilder(graph.label(v))
                        .append(" — degree ").append(graph.degree(v));
                if (slotOf != null) {
                    if (slotOf[v] >= 0) {
                        tip.append(" · exam slot ").append(slotOf[v] + 1);
                    } else {
                        tip.append(" · (not in selected exam subset)");
                    }
                }
                if (cover != null && cover[v]) {
                    tip.append(" · in vertex cover");
                }
                return tip.toString();
            }
        }
        return null;
    }

    private void layoutNodes() {
        int w = getWidth();
        int h = getHeight();
        double cx = w / 2.0;
        double cy = h / 2.0;
        double radius = Math.max(60, Math.min(w, h) / 2.0 - NODE_R - 28);
        for (int pos = 0; pos < graph.n; pos++) {
            double angle = -Math.PI / 2 + 2 * Math.PI * pos / graph.n;
            xs[layoutOrder[pos]] = cx + radius * Math.cos(angle);
            ys[layoutOrder[pos]] = cy + radius * Math.sin(angle);
        }
    }

    private Color nodeColor(int v) {
        if (slotOf != null && slotOf[v] >= 0 && slotCount > 0) {
            return SLOT_COLORS[slotOf[v] % SLOT_COLORS.length];
        }
        return colorForCode(graph.label(v));
    }

    static Color colorForCode(String code) {
        Color c = DEPT_COLORS.get(deptOf(code));
        return c == null ? GuiTheme.ACCENT : c;
    }

    private static String deptOf(String code) {
        int i = 0;
        while (i < code.length() && !Character.isDigit(code.charAt(i))) {
            i++;
        }
        return code.substring(0, i);
    }
}
