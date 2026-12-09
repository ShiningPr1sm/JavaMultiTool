package ui.components;

import ui.UIStyle;

import javax.swing.*;
import java.awt.*;
import java.util.function.Function;

public class StyledComboBox<E> extends JComboBox<E> {
    private final Function<Object, String> labelMapper;

    public StyledComboBox(E[] items) {
        this(items, value -> value == null ? "" : value.toString());
    }

    public StyledComboBox(E[] items, Function<Object, String> labelMapper) {
        super(items);
        this.labelMapper = labelMapper;
        UIStyle.styleComboBox(this);
        setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                label.setOpaque(true);
                if (isEnabled()) {
                    label.setBackground(isSelected ? UIStyle.BUTTON_HOVER : UIStyle.BUTTON_BG);
                    label.setForeground(UIStyle.TEXT_COLOR);
                } else {
                    label.setBackground(UIStyle.SIDE_BOX);
                    label.setForeground(UIStyle.BORDER_COLOR.brighter());
                }
                label.setText(labelMapper.apply(value));
                return label;
            }
        });
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setBackground(enabled ? UIStyle.BUTTON_BG : UIStyle.SIDE_BOX);
        setForeground(enabled ? UIStyle.TEXT_COLOR : UIStyle.BORDER_COLOR.brighter());
        repaint();
    }
}
