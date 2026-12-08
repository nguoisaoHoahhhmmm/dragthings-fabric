package dragthings.client.gui.tooltip;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Arranges the body lines so they never run off the screen: when they do not
 * fit in the given height they are split into columns, filled top to bottom
 * then left to right, with the rows balanced between the columns.
 */
public final class TooltipLayout {

    private static final int COLUMN_GAP = 18;

    public final List<List<Component>> columns;
    /** X of each column's left edge, from the panel's left edge. */
    public final int[] columnX;
    /** Width of each column's widest line. */
    public final int[] columnWidth;
    public final int lineHeight;
    /** Vertical padding above and below the body (smaller in compact mode). */
    public final int paddingY;
    public final int width;
    public final int height;

    private TooltipLayout(List<List<Component>> columns, int[] columnX, int[] columnWidth,
                          int lineHeight, int paddingY, int width, int height) {
        this.columns = columns;
        this.columnX = columnX;
        this.columnWidth = columnWidth;
        this.lineHeight = lineHeight;
        this.paddingY = paddingY;
        this.width = width;
        this.height = height;
    }

    public boolean isSingleColumn() { return columns.size() <= 1; }

    public static TooltipLayout of(Font font, List<Component> body, int maxHeight) {
        boolean compact = TooltipSettings.compact();
        int paddingX = TooltipSettings.layoutPaddingX();
        int lineHeight = font.lineHeight + (compact ? 0 : 2);
        // Keep the first line below the frame line even in compact mode.
        int paddingY = Math.max(compact ? 3 : TooltipSettings.layoutPaddingY(),
                TooltipSettings.frameLineThickness());
        int maxRows = Math.max(1, (maxHeight - paddingY * 2 + 2) / lineHeight);
        int n = body.size();
        int cols = Math.max(1, (int) Math.ceil(n / (double) maxRows));
        int rows = Math.max(1, (int) Math.ceil(n / (double) cols));

        List<List<Component>> columns = new ArrayList<>();
        for (int c = 0; c < cols; c++) {
            int from = c * rows;
            if (from >= n) break;
            columns.add(new ArrayList<>(body.subList(from, Math.min(n, from + rows))));
        }

        int[] columnX = new int[columns.size()];
        int[] columnWidth = new int[columns.size()];
        int x = paddingX;
        for (int c = 0; c < columns.size(); c++) {
            int colW = 0;
            for (Component line : columns.get(c)) colW = Math.max(colW, font.width(line));
            columnX[c] = x;
            columnWidth[c] = colW;
            x += colW + (c < columns.size() - 1 ? COLUMN_GAP : 0);
        }
        int width = x + paddingX;
        int height = Math.min(n, rows) * lineHeight - 2 + paddingY * 2;
        return new TooltipLayout(columns, columnX, columnWidth, lineHeight, paddingY, width, height);
    }
}