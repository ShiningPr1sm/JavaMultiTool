package ui.dailytracker;

import db.NutritionRepository;
import db.ProductEntry;
import db.ProductRepository;
import db.PurchaseEntry;
import db.PurchasesRepository;
import ui.StyledDialog;
import ui.UIStyle;
import util.AppLogger;
import util.DateUtils;
import util.I18n;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.Collator;
import java.util.ArrayList;
import java.util.List;

public class PurchasesPanel extends JPanel {
    private static final String[] CURRENCIES = {"CNY", "EUR", "GBP", "JPY", "KZT", "RUB", "UAH", "USD"};

    private final PurchasesRepository repo;
    private final ProductRepository productsRepo;
    private final NutritionRepository nutritionRepo;
    private final JTextField dateField, itemField, priceField;
    private final JComboBox<String> currencyBox;
    private final JComboBox<ProductEntry> catalogBox;
    private final JCheckBox includeCalBox;
    private final DefaultTableModel model;
    private final JTable table;
    private final List<Integer> rowIds = new ArrayList<>();
    private final JLabel totalLabel;
    private final Runnable onDataChanged;
    private boolean reloadingCatalog;

    public PurchasesPanel(PurchasesRepository repo, ProductRepository productsRepo,
                          NutritionRepository nutritionRepo, Runnable onDataChanged) {
        this.repo = repo;
        this.productsRepo = productsRepo;
        this.nutritionRepo = nutritionRepo;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, 10));
        setBackground(UIStyle.BG_COLOR);
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        dateField = field(10);
        dateField.setText(DateUtils.todayDisplay());
        itemField = field(12);
        priceField = field(10);

        JLabel itemLabel = label(I18n.t("purchases.item"));
        JLabel currencyLabel = label(I18n.t("catalog.col.currency") + ":");
        int sharedLabelWidth = Math.max(itemLabel.getPreferredSize().width, currencyLabel.getPreferredSize().width);
        Dimension sharedLabelSize = new Dimension(sharedLabelWidth, itemLabel.getPreferredSize().height);
        itemLabel.setPreferredSize(sharedLabelSize);
        itemLabel.setMinimumSize(sharedLabelSize);
        currencyLabel.setPreferredSize(sharedLabelSize);
        currencyLabel.setMinimumSize(sharedLabelSize);

        JLabel priceLabel = label(I18n.t("catalog.price"));
        Dimension priceLabelSize = new Dimension(140, priceLabel.getPreferredSize().height);
        priceLabel.setPreferredSize(priceLabelSize);
        priceLabel.setMinimumSize(priceLabelSize);

        currencyBox = new JComboBox<>(CURRENCIES);
        UIStyle.styleComboBox(currencyBox);
        currencyBox.setSelectedItem("EUR");
        Dimension currencySize = new Dimension(itemField.getPreferredSize().width, 32);
        currencyBox.setPreferredSize(currencySize);
        currencyBox.setMinimumSize(currencySize);

        JButton addBtn = new JButton(I18n.t("common.add"));
        UIStyle.styleButton(addBtn);
        addBtn.addActionListener(e -> addPurchase());

        includeCalBox = new JCheckBox(I18n.t("purchases.includeCal"));
        UIStyle.styleCheckbox(includeCalBox);
        includeCalBox.setEnabled(false);

        catalogBox = new JComboBox<>();
        UIStyle.styleComboBox(catalogBox);
        catalogBox.setPreferredSize(new Dimension(460, 30));
        catalogBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                Object display = (value instanceof ProductEntry p) ? p.name() : I18n.t("nutrition.selectCatalog");
                JLabel lbl = (JLabel) super.getListCellRendererComponent(list, display, index, isSelected, cellHasFocus);
                lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
                lbl.setOpaque(true);
                if (isSelected) {
                    lbl.setBackground(UIStyle.BUTTON_HOVER);
                    lbl.setForeground(UIStyle.ACCENT_COLOR);
                } else {
                    lbl.setBackground(UIStyle.BUTTON_BG);
                    lbl.setForeground(UIStyle.TEXT_COLOR);
                }
                lbl.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                return lbl;
            }
        });
        catalogBox.addActionListener(e -> onCatalogSelected());

        JButton weightedBtn = new JButton(I18n.t("nutrition.weightedButton"));
        UIStyle.styleButton(weightedBtn);
        weightedBtn.addActionListener(e -> openWeightedDialog());

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 5, 4, 5);

        c.gridy = 0;
        c.gridx = 0; form.add(label(I18n.t("daily.date")), c);
        c.gridx = 1; form.add(dateField, c);
        c.gridx = 2; form.add(itemLabel, c);
        c.gridx = 3; form.add(itemField, c);
        c.gridx = 4; form.add(addBtn, c);

        c.gridy = 1;
        c.gridx = 0; form.add(priceLabel, c);
        c.gridx = 1; form.add(priceField, c);
        c.gridx = 2; form.add(currencyLabel, c);
        c.gridx = 3; form.add(currencyBox, c);

        c.gridy = 2;
        c.gridx = 0;
        c.gridwidth = 2;
        form.add(includeCalBox, c);
        c.gridwidth = 1;

        c.gridy = 3;
        c.gridx = 0; form.add(label(I18n.t("nutrition.fromCatalog")), c);
        c.gridx = 1;
        c.gridwidth = 4;
        form.add(catalogBox, c);
        c.gridwidth = 1;
        c.gridx = 5; form.add(weightedBtn, c);

        JPanel filler = new JPanel();
        filler.setOpaque(false);
        c.gridy = 0;
        c.gridx = 5;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(filler, c);

        model = new DefaultTableModel(new String[]{I18n.t("purchases.col.item"), I18n.t("catalog.col.price"), I18n.t("catalog.col.currency")}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(model);
        table.setBackground(UIStyle.SECONDARY_BG);
        table.setForeground(Color.WHITE);
        table.setGridColor(UIStyle.BORDER_COLOR);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(true);
        table.getColumnModel().getColumn(0).setPreferredWidth(260);
        table.getColumnModel().getColumn(1).setPreferredWidth(100);
        table.getColumnModel().getColumn(2).setPreferredWidth(90);
        UIStyle.styleTable(table);

        JScrollPane scroll = new JScrollPane(table);
        UIStyle.styleScrollBar(scroll);
        scroll.setBorder(BorderFactory.createLineBorder(UIStyle.BORDER_COLOR));
        scroll.getViewport().setBackground(UIStyle.SECONDARY_BG);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        JButton deleteBtn = new JButton(I18n.t("common.deleteSelected"));
        UIStyle.styleButton(deleteBtn);
        deleteBtn.addActionListener(e -> deleteSelected());
        deleteBtn.setForeground(UIStyle.DEL_BUTTON_COLOR);
        totalLabel = new JLabel(I18n.t("purchases.totalDash"));
        totalLabel.setForeground(UIStyle.ACCENT_COLOR);
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        bottom.add(deleteBtn, BorderLayout.WEST);
        bottom.add(totalLabel, BorderLayout.EAST);

        add(form, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        reloadCatalog();
        refreshTable();
    }

    private void openWeightedDialog() {
        ProductEntry p = (ProductEntry) catalogBox.getSelectedItem();
        if (p == null) {
            StyledDialog.show(SwingUtilities.windowForComponent(this), I18n.t("nutrition.weighted.errProduct"));
            return;
        }
        if (p.calories() == null) {
            StyledDialog.show(SwingUtilities.windowForComponent(this), I18n.t("nutrition.weighted.errNoCalories"));
            return;
        }
        String dateISO = validDateISO();
        if (dateISO == null) return;

        WeightedEntryDialog.Result r = WeightedEntryDialog.show(SwingUtilities.windowForComponent(this), p);
        if (r == null || r.price() == null) return;
        String currency = p.currency() != null ? p.currency() : (String) currencyBox.getSelectedItem();
        int purchaseId = repo.addPurchase(dateISO, p.name(), r.price(), currency);
        nutritionRepo.addFoodLinked(dateISO, p.name(), r.calories(), purchaseId);
        AppLogger.info("Purchases: weighed '" + p.name() + "' " + r.weight()
                + "g = " + r.calories() + " kcal, " + r.price() + " " + currency + " for " + dateISO);
        refreshTable();
        notifyChanged();
    }

    private void addPurchase() {
        String dateISO = validDateISO();
        if (dateISO == null) {
            StyledDialog.show(SwingUtilities.windowForComponent(this), I18n.t("daily.error.dateFormat"));
            return;
        }
        String item = itemField.getText().trim();
        if (item.isEmpty()) {
            StyledDialog.show(SwingUtilities.windowForComponent(this), I18n.t("purchases.err.item"));
            return;
        }
        double price;
        try {
            price = Double.parseDouble(priceField.getText().trim());
        } catch (NumberFormatException ex) {
            StyledDialog.show(SwingUtilities.windowForComponent(this), I18n.t("daily.error.priceNumber"));
            return;
        }
        if (price < 0) {
            StyledDialog.show(SwingUtilities.windowForComponent(this), I18n.t("daily.error.priceNegative"));
            return;
        }
        String currency = (String) currencyBox.getSelectedItem();
        int purchaseId = repo.addPurchase(dateISO, item, price, currency);
        if (includeCalBox.isSelected() && purchaseId > 0) {
            ProductEntry p = (ProductEntry) catalogBox.getSelectedItem();
            if (p != null && p.calories() != null && p.calories() > 0) {
                nutritionRepo.addFoodLinked(dateISO, item, p.calories(), purchaseId);
                AppLogger.info("Purchases: included " + p.calories() + " kcal from '" + item + "' for " + dateISO);
            }
        }
        AppLogger.info("Purchases: added '" + item + "' " + price + " " + currency + " for " + dateISO);
        itemField.setText("");
        priceField.setText("");
        refreshTable();
        notifyChanged();
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            StyledDialog.show(SwingUtilities.windowForComponent(this), I18n.t("purchases.err.selectDelete"));
            return;
        }
        int id = rowIds.get(row);
        repo.deletePurchase(id);
        nutritionRepo.deleteByPurchaseId(id);
        AppLogger.info("Purchases: deleted entry id=" + id);
        refreshTable();
        notifyChanged();
    }

    private void refreshTable() {
        model.setRowCount(0);
        rowIds.clear();
        String date = validDateISO();
        if (date == null) {
            totalLabel.setText(I18n.t("purchases.totalDash"));
            return;
        }
        try {
            for (PurchaseEntry entry : repo.listByDate(date)) {
                rowIds.add(entry.id());
                model.addRow(new Object[]{entry.itemName(), String.format("%.2f", entry.price()), entry.currency()});
            }
        } catch (Exception e) {
            AppLogger.error("PurchasesPanel: failed to load entries - " + e.getMessage());
        }
        StringBuilder sb = new StringBuilder(I18n.t("purchases.totalLabel"));
        try {
            List<String> currencies = repo.getCurrenciesForDate(date);
            if (currencies.isEmpty()) {
                totalLabel.setText(I18n.t("purchases.totalDash"));
                return;
            } else {
                for (String cur : currencies) {
                    sb.append(" ").append(String.format("%.2f", repo.totalForCurrency(date, cur))).append(" ").append(cur).append("  ");
                }
            }
        } catch (Exception e) {
            AppLogger.error("PurchasesPanel: failed to compute totals - " + e.getMessage());
        }
        totalLabel.setText(sb.toString().trim());
    }

    /** Reloads the purchase table for the date shown in the date field. */
    public void refresh() {
        refreshTable();
    }

    private void notifyChanged() {
        if (onDataChanged != null) onDataChanged.run();
    }

    public void reloadCatalog() {
        ProductEntry selected = (ProductEntry) catalogBox.getSelectedItem();
        reloadingCatalog = true;
        catalogBox.removeAllItems();
        List<ProductEntry> all = new ArrayList<>(productsRepo.listAll());
        Collator col = Collator.getInstance(I18n.locale());
        col.setStrength(Collator.SECONDARY);
        all.sort((a, b) -> col.compare(a.name(), b.name()));
        for (ProductEntry p : all) catalogBox.addItem(p);
        ProductEntry match = null;
        if (selected != null) {
            for (ProductEntry p : all) {
                if (p.id() == selected.id()) {
                    match = p;
                    break;
                }
            }
        }
        if (match != null) catalogBox.setSelectedItem(match);
        else includeCalBox.setEnabled(false);
        reloadingCatalog = false;
    }

    private void onCatalogSelected() {
        if (reloadingCatalog) return;
        ProductEntry p = (ProductEntry) catalogBox.getSelectedItem();
        if (p == null) {
            includeCalBox.setEnabled(false);
            return;
        }
        itemField.setText(p.name());
        if (p.price() != null) priceField.setText(String.format("%.2f", p.price()));
        if (p.currency() != null && !p.currency().isBlank()) currencyBox.setSelectedItem(p.currency());
        boolean hasCal = p.calories() != null && p.calories() > 0;
        includeCalBox.setEnabled(hasCal);
        if (!hasCal) includeCalBox.setSelected(false);
    }

    private String validDateISO() {
        String text = dateField.getText().trim();
        if (text.isEmpty()) return null;
        try {
            return DateUtils.toISO(DateUtils.parseDisplay(text));
        } catch (Exception e) {
            return null;
        }
    }

    private JTextField field(int columns) {
        JTextField f = new JTextField(columns);
        UIStyle.styleTextField(f);
        f.setMinimumSize(f.getPreferredSize());
        return f;
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(UIStyle.TEXT_COLOR);
        return l;
    }
}