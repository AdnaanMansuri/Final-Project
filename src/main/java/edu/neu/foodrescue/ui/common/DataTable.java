package edu.neu.foodrescue.ui.common;

import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseEvent;
import javax.swing.JTable;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;

/** JTable with the app's styling, a tooltip that shows the full text of truncated cells, and width helpers. */
public class DataTable extends JTable {

    public DataTable(TableModel model) {
        super(model);
        UIStyle.styleTable(this);
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        Point p = e.getPoint();
        int row = rowAtPoint(p);
        int col = columnAtPoint(p);
        if (row < 0 || col < 0) {
            return null;
        }
        Object value = getValueAt(row, col);
        if (value == null) {
            return null;
        }
        String text = value.toString();
        Component c = prepareRenderer(getCellRenderer(row, col), row, col);
        boolean truncated = c.getPreferredSize().width > getColumnModel().getColumn(col).getWidth();
        return truncated && !text.isBlank() ? text : null;
    }

    /** Preferred widths in pixels, in column order; the table still stretches to fill the space. */
    public void setColumnWidths(int... widths) {
        TableColumnModel cm = getColumnModel();
        for (int i = 0; i < widths.length && i < cm.getColumnCount(); i++) {
            cm.getColumn(i).setPreferredWidth(widths[i]);
        }
    }
}
