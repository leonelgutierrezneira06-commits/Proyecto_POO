package pe.edu.utp.proyecto_poo.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Capa de presentación independiente: contiene solamente Swing y datos visuales de muestra.
 * La integración futura debe conectar servicios reales sin reemplazar las estrategias del grupo.
 */
public final class HelioControlFrame extends JFrame {
    private static final String RESUMEN = "resumen";
    private static final String DISPOSITIVOS = "dispositivos";
    private static final String SIMULADOR = "simulador";
    private static final String HISTORIAL = "historial";
    private static final String ESTRATEGIAS = "estrategias";
    private static final Color AQUA = new Color(56, 214, 184);

    private final CardLayout cards = new CardLayout();
    private final JPanel views = new JPanel(cards);
    private final Map<String, JButton> menu = new LinkedHashMap<>();
    private final JLabel heading = UiKit.label("Vista general", 27, true, UiKit.TEXT);
    private final JLabel subheading = UiKit.label("Panel de control energético", 13, false, UiKit.MUTED);
    private final DefaultTableModel deviceModel = readOnlyModel("ID", "DISPOSITIVO", "TIPO", "POTENCIA (W)", "ESTADO");
    private final DefaultTableModel historyModel = readOnlyModel("FECHA", "EQUIPO", "ESTRATEGIA", "CONSUMO", "AHORRO");
    private final JTable deviceTable = UiKit.table(deviceModel);
    private final JTable historyTable = UiKit.table(historyModel);
    private final JTextField deviceSearch = UiKit.field("");
    private final JComboBox<String> deviceChoice = new JComboBox<>(new String[]{"PC de oficina", "Laptop de laboratorio", "Servidor de pruebas"});
    private final JComboBox<String> strategyChoice = new JComboBox<>(new String[]{"Automático", "Eco", "Performance (Java)", "Adaptive (Scala)"});
    private final JSpinner consumption = new JSpinner(new SpinnerNumberModel(100, 0, 50000, 10));
    private final JSpinner load = new JSpinner(new SpinnerNumberModel(60, 0, 100, 5));
    private final JSpinner temperature = new JSpinner(new SpinnerNumberModel(60, -30, 120, 1));
    private final JLabel previewValue = UiKit.label("— W", 36, true, UiKit.GREEN);
    private final JLabel previewTitle = UiKit.label("Conexión pendiente", 18, true, UiKit.TEXT);
    private final JLabel previewMessage = UiKit.label("Esta rama contiene únicamente la interfaz gráfica.", 13, false, UiKit.MUTED);

    public HelioControlFrame() {
        super("HelioControl · Interfaz gráfica");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1024, 680));
        setSize(1320, 840);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiKit.BG);
        fillSampleTables();
        add(sidebar(), BorderLayout.WEST);
        add(center(), BorderLayout.CENTER);
        add(footer(), BorderLayout.SOUTH);
        show(RESUMEN);
    }

    private static DefaultTableModel readOnlyModel(String... headers) {
        return new DefaultTableModel(headers, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private void fillSampleTables() {
        deviceModel.addRow(new Object[]{"D-001", "PC de oficina", "Computadora", "350", "Demo"});
        deviceModel.addRow(new Object[]{"D-002", "Laptop de laboratorio", "Portátil", "120", "Demo"});
        deviceModel.addRow(new Object[]{"D-003", "Servidor de pruebas", "Servidor", "600", "Demo"});
        historyModel.addRow(new Object[]{"EJEMPLO", "PC de oficina", "Performance", "100 W", "5 %"});
        historyModel.addRow(new Object[]{"EJEMPLO", "Laptop de laboratorio", "Eco", "120 W", "12 %"});
        historyModel.addRow(new Object[]{"EJEMPLO", "Servidor de pruebas", "Adaptive", "200 W", "10 %"});
    }

    private JPanel sidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setPreferredSize(new Dimension(244, 0));
        side.setBorder(new EmptyBorder(30, 15, 24, 15));
        side.setBackground(UiKit.NAVY);
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JPanel logo = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        logo.setOpaque(false);
        logo.add(UiKit.label("✦", 29, true, AQUA));
        JPanel brand = vertical();
        brand.add(UiKit.label("HELIOCONTROL", 17, true, Color.WHITE));
        brand.add(UiKit.label("Energy Management", 11, false, new Color(150, 171, 196)));
        logo.add(brand);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(logo);
        top.add(Box.createVerticalStrut(46));
        JLabel section = UiKit.label("  MENÚ PRINCIPAL", 11, true, new Color(123, 146, 174));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(section);
        top.add(Box.createVerticalStrut(16));
        addMenu(top, RESUMEN, "◫    Vista general");
        addMenu(top, DISPOSITIVOS, "▤    Dispositivos");
        addMenu(top, SIMULADOR, "◉    Simulador");
        addMenu(top, HISTORIAL, "◷    Historial");
        addMenu(top, ESTRATEGIAS, "⚙    Estrategias");
        side.add(top, BorderLayout.NORTH);
        JPanel bottom = vertical();
        bottom.add(UiKit.label("●  Vista de demostración", 12, true, AQUA));
        bottom.add(Box.createVerticalStrut(8));
        bottom.add(UiKit.label("Rama: interfaz-grafica", 11, false, new Color(160, 177, 200)));
        bottom.add(Box.createVerticalStrut(7));
        bottom.add(UiKit.label("Sin base de datos ni motor", 11, false, new Color(160, 177, 200)));
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    private void addMenu(JPanel parent, String id, String text) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D p = (Graphics2D) g.create();
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean selected = Boolean.TRUE.equals(getClientProperty("selected"));
                p.setColor(selected ? new Color(39, 63, 92) : getModel().isRollover() ? UiKit.NAVY_HOVER : UiKit.NAVY);
                p.fillRoundRect(0, 0, getWidth(), getHeight(), 13, 13);
                if (selected) { p.setColor(AQUA); p.fillRoundRect(0, 11, 4, getHeight() - 22, 4, 4); }
                p.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(UiKit.font(13, true));
        b.setForeground(new Color(187, 201, 219));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(new EmptyBorder(13, 14, 13, 8));
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 49));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.addActionListener(e -> show(id));
        parent.add(b);
        parent.add(Box.createVerticalStrut(7));
        menu.put(id, b);
    }

    private JPanel center() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UiKit.BG);
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(26, 30, 18, 30));
        JPanel titles = vertical();
        titles.add(heading);
        titles.add(Box.createVerticalStrut(5));
        titles.add(subheading);
        top.add(titles, BorderLayout.WEST);
        JPanel topRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 9));
        topRight.setOpaque(false);
        topRight.add(UiKit.label(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("es-PE"))), 12, false, UiKit.MUTED));
        JButton sync = UiKit.button("↻  Conectar", UiKit.WHITE, UiKit.TEXT);
        sync.addActionListener(e -> showPending("Actualización de datos"));
        topRight.add(sync);
        top.add(topRight, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);
        views.setOpaque(false);
        views.add(scroll(summaryView()), RESUMEN);
        views.add(scroll(deviceView()), DISPOSITIVOS);
        views.add(scroll(simulatorView()), SIMULADOR);
        views.add(scroll(historyView()), HISTORIAL);
        views.add(scroll(strategyView()), ESTRATEGIAS);
        panel.add(views, BorderLayout.CENTER);
        return panel;
    }

    private JPanel footer() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(10, 30, 10, 28));
        p.add(UiKit.label("MODO DEMOSTRACIÓN · Datos ficticios · Sin persistencia", 11, false, UiKit.MUTED), BorderLayout.WEST);
        p.add(UiKit.label("HELIOCONTROL · INTERFAZ", 10, true, UiKit.MUTED), BorderLayout.EAST);
        return p;
    }

    private JPanel summaryView() {
        JPanel p = body();
        p.add(header("Panel de indicadores", "Ejemplos visuales; los valores reales se conectarán después"));
        p.add(Box.createVerticalStrut(18));
        JPanel metrics = new JPanel(new GridLayout(1, 4, 14, 0));
        metrics.setOpaque(false);
        metrics.setMaximumSize(new Dimension(Integer.MAX_VALUE, 146));
        metrics.add(metric("DISPOSITIVOS", "03", "Equipos de muestra", UiKit.BLUE));
        metrics.add(metric("SIMULACIONES", "—", "Motor pendiente", UiKit.GREEN));
        metrics.add(metric("AHORRO PROMEDIO", "—", "Cálculo pendiente", new Color(193, 130, 33)));
        metrics.add(metric("ESTRATEGIAS", "03", "Eco · Performance · Adaptive", new Color(127, 86, 194)));
        p.add(metrics);
        p.add(Box.createVerticalStrut(19));
        JPanel horizontal = new JPanel(new GridLayout(1, 2, 16, 0));
        horizontal.setOpaque(false);
        horizontal.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        UiKit.Card graph = card("Comparación de potencia", "Ejemplo visual: no son mediciones reales");
        graph.add(new DemoChart(), BorderLayout.CENTER);
        horizontal.add(graph);
        UiKit.Card recent = card("Actividad reciente", "Filas de demostración");
        JTable recentTable = UiKit.table(readOnlyModel("EQUIPO", "MODO", "AHORRO"));
        ((DefaultTableModel)recentTable.getModel()).addRow(new Object[]{"PC de oficina", "Performance", "5 %"});
        ((DefaultTableModel)recentTable.getModel()).addRow(new Object[]{"Laptop laboratorio", "Eco", "12 %"});
        ((DefaultTableModel)recentTable.getModel()).addRow(new Object[]{"Servidor de pruebas", "Adaptive", "10 %"});
        recent.add(new JScrollPane(recentTable), BorderLayout.CENTER);
        horizontal.add(recent);
        p.add(horizontal);
        p.add(Box.createVerticalStrut(18));
        p.add(hint("Estos números y registros son únicamente de muestra. Conectaremos los servicios del grupo después del merge."));
        return p;
    }

    private JPanel deviceView() {
        JPanel p = body();
        p.add(header("Gestión de dispositivos", "Tabla visual lista para conectar al repositorio SQLite"));
        p.add(Box.createVerticalStrut(18));
        UiKit.Card card = card("Dispositivos registrados", "Ejemplos sin persistencia");
        JPanel controls = new JPanel(new BorderLayout(12, 0));
        controls.setOpaque(false);
        deviceSearch.setToolTipText("Buscar por nombre, tipo o ID");
        deviceSearch.setPreferredSize(new Dimension(270, 40));
        controls.add(deviceSearch, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton add = UiKit.button("+  Nuevo equipo", UiKit.BLUE, Color.WHITE);
        JButton edit = UiKit.button("Editar", UiKit.WHITE, UiKit.TEXT);
        JButton delete = UiKit.button("Eliminar", UiKit.WHITE, UiKit.RED);
        add.addActionListener(e -> showPending("Registrar equipo"));
        edit.addActionListener(e -> showPending("Editar equipo"));
        delete.addActionListener(e -> showPending("Eliminar equipo"));
        actions.add(add); actions.add(edit); actions.add(delete);
        controls.add(actions, BorderLayout.EAST);
        card.add(controls, BorderLayout.NORTH);
        JScrollPane tableScroll = new JScrollPane(deviceTable);
        tableScroll.setPreferredSize(new Dimension(650, 290));
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        card.add(tableScroll, BorderLayout.CENTER);
        p.add(card);
        p.add(Box.createVerticalStrut(18));
        p.add(hint("Las acciones Nuevo, Editar y Eliminar todavía no modifican datos. El equipo conectará estas acciones a SQLite."));
        TableRowSorter<DefaultTableModel> filter = new TableRowSorter<>(deviceModel);
        deviceTable.setRowSorter(filter);
        deviceSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void update() {
                try { filter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(deviceSearch.getText()))); }
                catch (Exception ignored) { filter.setRowFilter(null); }
            }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { update(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { update(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { update(); }
        });
        return p;
    }

    private JPanel simulatorView() {
        JPanel p = body();
        p.add(header("Simulador energético", "Formulario de entrada listo para conectar al motor de estrategias"));
        p.add(Box.createVerticalStrut(18));
        JPanel layout = new JPanel(new GridLayout(1, 2, 18, 0));
        layout.setOpaque(false);
        layout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 450));
        UiKit.Card input = card("Configura la evaluación", "Parámetros visuales");
        JPanel form = vertical();
        form.add(formRow("Dispositivo", deviceChoice));
        form.add(Box.createVerticalStrut(10));
        form.add(formRow("Estrategia", strategyChoice));
        form.add(Box.createVerticalStrut(10));
        form.add(formRow("Consumo estimado (W)", consumption));
        form.add(Box.createVerticalStrut(10));
        form.add(formRow("Carga (%)", load));
        form.add(Box.createVerticalStrut(10));
        form.add(formRow("Temperatura (°C)", temperature));
        form.add(Box.createVerticalStrut(18));
        JButton run = UiKit.button("▶  Ejecutar simulación", UiKit.BLUE, Color.WHITE);
        run.addActionListener(e -> {
            previewTitle.setText("Motor todavía no conectado");
            previewValue.setText("— W");
            previewMessage.setText("La interfaz recogió los datos, pero no calcula resultados.");
            showPending("Ejecutar simulación");
        });
        form.add(run);
        input.add(form, BorderLayout.CENTER);
        layout.add(input);
        UiKit.Card result = card("Resultado de la evaluación", "Área reservada para el resultado real");
        JPanel panel = vertical();
        panel.add(Box.createVerticalStrut(18));
        panel.add(previewTitle);
        panel.add(Box.createVerticalStrut(28));
        panel.add(previewValue);
        panel.add(Box.createVerticalStrut(18));
        panel.add(previewMessage);
        panel.add(Box.createVerticalStrut(24));
        panel.add(UiKit.label("Estrategias: Eco / Performance / Adaptive", 13, true, UiKit.TEXT));
        panel.add(Box.createVerticalStrut(10));
        panel.add(hint("Se conectará al controlador del grupo; no se inventan ahorros ni lecturas reales."));
        result.add(panel, BorderLayout.CENTER);
        layout.add(result);
        p.add(layout);
        return p;
    }

    private JPanel historyView() {
        JPanel p = body();
        p.add(header("Historial de simulaciones", "Tabla visual lista para leer registros del equipo"));
        p.add(Box.createVerticalStrut(18));
        UiKit.Card card = card("Evaluaciones anteriores", "Datos de muestra, no guardados en SQLite");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton export = UiKit.button("Exportar CSV", UiKit.WHITE, UiKit.TEXT);
        export.addActionListener(e -> showPending("Exportar CSV"));
        actions.add(export);
        card.add(actions, BorderLayout.NORTH);
        JScrollPane table = new JScrollPane(historyTable);
        table.setPreferredSize(new Dimension(730, 330));
        table.setBorder(BorderFactory.createEmptyBorder());
        card.add(table, BorderLayout.CENTER);
        p.add(card);
        p.add(Box.createVerticalStrut(18));
        p.add(hint("El historial definitivo dependerá de RepositorioSimulaciones, que pertenece a la integración del grupo."));
        return p;
    }

    private JPanel strategyView() {
        JPanel p = body();
        p.add(header("Estrategias energéticas", "Vista de conexión entre el motor del equipo y la interfaz"));
        p.add(Box.createVerticalStrut(18));
        JPanel cards = new JPanel(new GridLayout(1, 3, 14, 0));
        cards.setOpaque(false);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 270));
        cards.add(strategyCard("Eco", "Ahorro energético", "Módulo del grupo", UiKit.GREEN));
        cards.add(strategyCard("Performance", "Prioridad rendimiento", "Guillermo · Java", UiKit.BLUE));
        cards.add(strategyCard("Adaptive", "Ajuste adaptativo", "Guillermo · Scala", new Color(134, 91, 200)));
        p.add(cards);
        p.add(Box.createVerticalStrut(18));
        p.add(hint("Esta interfaz no contiene las implementaciones de Strategy. El motor de selección se integrará más adelante."));
        return p;
    }

    private JPanel strategyCard(String name, String goal, String source, Color accent) {
        UiKit.Card card = UiKit.card();
        card.setLayout(new BorderLayout(0, 12));
        JPanel inner = vertical();
        JLabel indicator = UiKit.label("●", 29, true, accent);
        inner.add(indicator);
        inner.add(Box.createVerticalStrut(18));
        inner.add(UiKit.label(name, 21, true, UiKit.TEXT));
        inner.add(Box.createVerticalStrut(7));
        inner.add(UiKit.label(goal, 13, false, UiKit.MUTED));
        inner.add(Box.createVerticalStrut(28));
        inner.add(UiKit.label(source, 12, true, accent));
        card.add(inner, BorderLayout.NORTH);
        return card;
    }

    private UiKit.Card metric(String tag, String number, String detail, Color accent) {
        UiKit.Card c = UiKit.card();
        c.setLayout(new BorderLayout(0, 7));
        JLabel label = UiKit.label(tag, 10, true, UiKit.MUTED);
        JLabel value = UiKit.label(number, 30, true, accent);
        c.add(label, BorderLayout.NORTH);
        c.add(value, BorderLayout.CENTER);
        c.add(UiKit.label(detail, 11, false, UiKit.MUTED), BorderLayout.SOUTH);
        return c;
    }

    private UiKit.Card card(String name, String subtitle) {
        UiKit.Card card = UiKit.card();
        card.setLayout(new BorderLayout(0, 15));
        card.add(header(name, subtitle), BorderLayout.NORTH);
        return card;
    }

    private JPanel header(String title, String subtitle) {
        JPanel p = vertical();
        p.add(UiKit.label(title, 17, true, UiKit.TEXT));
        p.add(Box.createVerticalStrut(5));
        p.add(UiKit.label(subtitle, 12, false, UiKit.MUTED));
        return p;
    }

    private JPanel formRow(String label, javax.swing.JComponent component) {
        if (component instanceof JSpinner spinner) UiKit.decorateSpinner(spinner);
        JPanel row = new JPanel(new BorderLayout(0, 7));
        row.setOpaque(false);
        row.add(UiKit.label(label, 12, true, UiKit.TEXT), BorderLayout.NORTH);
        row.add(component, BorderLayout.CENTER);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 73));
        if (component instanceof JComboBox<?> combo) UiKit.decorateCombo(combo);
        return row;
    }

    private JPanel hint(String message) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 8));
        p.setOpaque(false);
        p.add(UiKit.label("ℹ", 14, true, UiKit.BLUE));
        JLabel l = UiKit.label("<html><span style='color:#6c7f99'>" + message + "</span></html>", 12, false, UiKit.MUTED);
        p.add(l);
        return p;
    }

    private static JPanel vertical() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        return p;
    }

    private JPanel body() {
        JPanel b = vertical();
        b.setBorder(new EmptyBorder(8, 30, 30, 30));
        b.setBackground(UiKit.BG);
        return b;
    }

    private static JScrollPane scroll(JPanel component) {
        JScrollPane p = new JScrollPane(component);
        p.setBorder(BorderFactory.createEmptyBorder());
        p.getViewport().setBackground(UiKit.BG);
        p.getVerticalScrollBar().setUnitIncrement(20);
        return p;
    }

    private void show(String id) {
        cards.show(views, id);
        for (Map.Entry<String, JButton> entry : menu.entrySet()) {
            boolean selected = entry.getKey().equals(id);
            entry.getValue().putClientProperty("selected", selected);
            entry.getValue().setForeground(selected ? Color.WHITE : new Color(187, 201, 219));
            entry.getValue().repaint();
        }
        switch (id) {
            case RESUMEN -> { heading.setText("Vista general"); subheading.setText("Indicadores y actividad del sistema energético"); }
            case DISPOSITIVOS -> { heading.setText("Dispositivos"); subheading.setText("Consulta y administra los equipos registrados"); }
            case SIMULADOR -> { heading.setText("Simulador"); subheading.setText("Configura las condiciones para la evaluación energética"); }
            case HISTORIAL -> { heading.setText("Historial"); subheading.setText("Consulta los resultados de las simulaciones"); }
            case ESTRATEGIAS -> { heading.setText("Estrategias"); subheading.setText("Selecciona y compara los modos energéticos"); }
            default -> { }
        }
    }

    private void showPending(String feature) {
        JOptionPane.showMessageDialog(this,
            feature + "\n\nEsta rama contiene solo la interfaz gráfica.\nLa funcionalidad se conectará al proyecto grupal después del merge.",
            "Pendiente de integración", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Gráfica visual de muestra, no representa resultados de un motor real. */
    private static final class DemoChart extends JPanel {
        DemoChart() { setOpaque(false); setPreferredSize(new Dimension(400, 180)); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D gg = (Graphics2D) g.create();
            gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int width = getWidth(), height = getHeight();
            if (width < 100 || height < 100) { gg.dispose(); return; }
            gg.setColor(new Color(231, 238, 246));
            for (int i = 0; i < 5; i++) {
                int y = 20 + i * (height - 44) / 4;
                gg.drawLine(14, y, width - 14, y);
            }
            double[] a = {0.76, 0.58, 0.94, 0.63, 0.84};
            double[] b = {0.63, 0.47, 0.81, 0.54, 0.72};
            for (int i = 0; i < a.length; i++) {
                int x = 30 + i * (width - 80) / a.length;
                int baseline = height - 25;
                int range = height - 70;
                gg.setColor(new Color(73, 103, 220));
                gg.fillRoundRect(x, baseline - (int)(range*a[i]), 19, (int)(range*a[i]), 6, 6);
                gg.setColor(new Color(39, 176, 151));
                gg.fillRoundRect(x + 22, baseline - (int)(range*b[i]), 19, (int)(range*b[i]), 6, 6);
            }
            gg.setColor(UiKit.MUTED);
            gg.setFont(UiKit.font(11, false));
            gg.drawString("Consumo original", 20, height - 5);
            gg.drawString("Consumo optimizado (muestra)", 165, height - 5);
            gg.dispose();
        }
    }
}
