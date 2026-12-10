package com.pms.ui.panels;

import com.pms.service.ReportService;
import com.pms.service.ServiceException;
import com.pms.ui.Refreshable;
import com.pms.ui.components.StyledButton;
import com.pms.ui.components.TablePane;
import com.pms.ui.components.TableStyler;
import com.pms.ui.dialogs.Dialogs;
import com.pms.util.UITheme;
import com.pms.util.UIUtils;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.util.List;

/**
 * Reports page: an on-screen summary built from SQLite plus real CSV exports
 * written into the {@code reports/} folder.
 *
 * Nothing here is decorative - every number comes from the database and every
 * export button writes a file that is checked before success is shown.
 */
public class ReportsPanel extends JPanel implements Refreshable {

    private static final String[] COLUMNS = {"Summary", "Value", "Note"};

    private final ReportService service = new ReportService();
    private final String actor;

    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final TablePane tablePane;
    private final JLabel exportStatus = new JLabel(" ");

    public ReportsPanel(String actor) {
        this.actor = actor == null || actor.isBlank() ? "Staff" : actor;
        this.tablePane = new TablePane(table, "No summary yet",
                "Press Refresh to read the latest numbers from the database.");

        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.APP_BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        add(UIUtils.header("Reports", "Office summary and CSV export"), BorderLayout.NORTH);

        add(summaryCard(), BorderLayout.CENTER);
        add(exportCard(), BorderLayout.SOUTH);
    }

    // -------------------------------------------------------------- summary

    private JPanel summaryCard() {
        JPanel card = UIUtils.card();

        StyledButton refresh = StyledButton.ghost("Refresh");
        refresh.addActionListener(e -> reload());

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        toolbar.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        toolbar.add(UIUtils.label("Office summary", UITheme.bold(UITheme.SIZE_BASE), UITheme.TEXT),
                BorderLayout.WEST);
        toolbar.add(refresh, BorderLayout.EAST);

        TableStyler.apply(table);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(tablePane, BorderLayout.CENTER);
        return card;
    }

    // --------------------------------------------------------------- export

    private JPanel exportCard() {
        JPanel card = UIUtils.card();

        StyledButton openFolder = StyledButton.ghost("Open Reports Folder");
        openFolder.addActionListener(e -> openReportsFolder());

        JPanel titles = new JPanel(new BorderLayout(0, 2));
        titles.setOpaque(false);
        titles.add(UIUtils.label("Export to CSV", UITheme.bold(UITheme.SIZE_BASE), UITheme.TEXT),
                BorderLayout.NORTH);
        titles.add(UIUtils.label("Choose a report - it is saved as a CSV file in the reports folder.",
                UITheme.regular(UITheme.SIZE_SMALL), UITheme.TEXT_SECONDARY), BorderLayout.SOUTH);

        JPanel toolbar = new JPanel(new BorderLayout(12, 0));
        toolbar.setOpaque(false);
        toolbar.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));
        toolbar.add(titles, BorderLayout.WEST);
        toolbar.add(openFolder, BorderLayout.EAST);

        // A fixed grid keeps the card height stable: FlowLayout would only wrap
        // after the height was already measured and push the card off-screen.
        JPanel buttons = new JPanel(new GridLayout(2, 4, 8, 6));
        buttons.setOpaque(false);
        for (ReportService.Report report : ReportService.REPORTS) {
            StyledButton button = StyledButton.secondary("Download " + report.label());
            button.setToolTipText(report.hint());
            button.addActionListener(e -> export(report));
            buttons.add(button);
        }

        exportStatus.setFont(UITheme.regular(UITheme.SIZE_SMALL));
        exportStatus.setForeground(UITheme.TEXT_SECONDARY);
        exportStatus.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));

        JPanel body = new JPanel(new BorderLayout(0, 0));
        body.setOpaque(false);
        body.add(buttons, BorderLayout.NORTH);
        body.add(exportStatus, BorderLayout.SOUTH);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private void export(ReportService.Report report) {
        try {
            Path file = service.export(report.key(), actor);
            exportStatus.setForeground(new java.awt.Color(0x05, 0x96, 0x69));
            exportStatus.setText("Last export: " + file.getFileName()
                    + "  (saved in the reports folder)");
            Dialogs.info(this, "Report saved",
                    "The report \"" + report.label() + "\" was written to:\n\n" + file);
            reload();
        } catch (ServiceException e) {
            exportStatus.setForeground(UITheme.ERROR);
            exportStatus.setText("The report was not written.");
            Dialogs.error(this, "Export failed", e.getMessage());
        } catch (Exception e) {
            exportStatus.setForeground(UITheme.ERROR);
            exportStatus.setText("The report was not written.");
            Dialogs.failed(this, "The report could not be written.", e);
        }
    }

    private void openReportsFolder() {
        try {
            Path folder = service.reportsFolder();
            java.nio.file.Files.createDirectories(folder);
            if (Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(folder.toFile());
            } else {
                Dialogs.info(this, "Reports folder",
                        "The CSV reports are saved in:\n\n" + folder);
            }
        } catch (Exception e) {
            Dialogs.error(this, "Reports folder",
                    "The folder could not be opened.\nReports are saved in:\n\n"
                            + service.reportsFolder());
        }
    }

    // --------------------------------------------------------------- reload

    private void reload() {
        try {
            List<String[]> rows = service.summary();
            model.setRowCount(0);
            for (String[] row : rows) {
                model.addRow(row);
            }
            tablePane.showRows(!rows.isEmpty());
        } catch (ServiceException e) {
            Dialogs.error(this, "Reports", e.getMessage());
        } catch (Exception e) {
            Dialogs.failed(this, "The summary could not be loaded.", e);
        }
    }

    @Override
    public void onPageShown() {
        reload();
    }
}
