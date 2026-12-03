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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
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
import pe.edu.utp.proyecto_poo.domain.DISPOSITIVO;
import pe.edu.utp.proyecto_poo.domain.REGISTRO;
import pe.edu.utp.proyecto_poo.launcher.EnergyService;

/**
 * Capa de presentación: muestra los datos de SQLite y delega toda la lógica en EnergyService.
 */
public final class HelioControlFrame extends JFrame {
    private static final String RESUMEN = "resumen";
    private static final String DISPOSITIVOS = "dispositivos";
    private static final String SIMULADOR = "simulador";
    private static final String HISTORIAL = "historial";
    private static final String ESTRATEGIAS = "estrategias";
    private static final Color AQUA = new Color(56, 214, 184);
    private static final Locale ES = Locale.forLanguageTag("es-PE");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
    /** Identificadores en el mismo orden que el selector; nulo significa selección automática. */
    private static final String[] STRATEGY_IDS = {null, "ECO_ENERGIA", "performance", "adaptive-scala"};
    private static final Map<String, String> STRATEGY_NAMES = Map.of(
            "ECO_ENERGIA", "Eco", "performance", "Performance", "adaptive-scala", "Adaptive");

    /** Equipo del selector: se muestra solo el nombre y se distingue por el objeto. */
    private record DeviceOption(DISPOSITIVO device) {
        @Override public String toString() { return device.getNombre(); }
    }

    /** Operación que puede fallar y cuyo error se muestra al usuario. */
    @FunctionalInterface
    private interface Action { void run() throws Exception; }

    private final EnergyService service;
    private List<DISPOSITIVO> devices = List.of();
    private List<REGISTRO> history = List.of();
    private final JLabel deviceCount = UiKit.label("00", 30, true, UiKit.BLUE);
    private final JLabel simulationCount = UiKit.label("—", 30, true, UiKit.GREEN);
    private final JLabel averageSaving = UiKit.label("—", 30, true, new Color(193, 130, 33));
    private final DefaultTableModel recentModel = readOnlyModel("EQUIPO", "MODO", "AHORRO");
    private final PowerChart chart = new PowerChart();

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
    private final JComboBox<DeviceOption> deviceChoice = new JComboBox<>();
    private final JComboBox<String> strategyChoice = new JComboBox<>(new String[]{"Automático", "Eco", "Performance (Java)", "Adaptive (Scala)"});
    private final JSpinner consumption = new JSpinner(new SpinnerNumberModel(100.0, 0.0, 1_000_000.0, 10.0));
    private final JSpinner load = new JSpinner(new SpinnerNumberModel(60.0, 0.0, 100.0, 5.0));
    private final JSpinner temperature = new JSpinner(new SpinnerNumberModel(60.0, -30.0, 120.0, 1.0));
    private final JLabel previewValue = UiKit.label("— W", 36, true, UiKit.GREEN);
    private final JLabel previewTitle = UiKit.label("Listo para evaluar", 18, true, UiKit.TEXT);
    private final JLabel previewMessage = UiKit.label("Elige un equipo y ejecuta la simulación.", 13, false, UiKit.MUTED);

    public HelioControlFrame(EnergyService service) {
        super("HelioControl · Interfaz gráfica");
        this.service = service;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1024, 680));
        setSize(1320, 840);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiKit.BG);
        deviceChoice.addActionListener(e -> {
            if (deviceChoice.getSelectedItem() instanceof DeviceOption o) consumption.setValue(o.device().getConsumoVatios());
        });
        add(sidebar(), BorderLayout.WEST);
        add(center(), BorderLayout.CENTER);
        add(footer(), BorderLayout.SOUTH);
        show(RESUMEN);
        attempt(this::refresh);
    }

    private static DefaultTableModel readOnlyModel(String... headers) {
        return new DefaultTableModel(headers, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    /** Vuelve a leer SQLite y actualiza tablas, indicadores, gráfico y selector. */
    private void refresh() throws Exception {
        devices = service.dispositivos();
        history = service.registros();
        deviceModel.setRowCount(0);
        devices.forEach(d -> deviceModel.addRow(new Object[]{String.format("D-%03d", d.getId()), d.getNombre(),
            d.getTipo(), number(d.getConsumoVatios()), "Registrado"}));
        historyModel.setRowCount(0);
        history.forEach(r -> historyModel.addRow(new Object[]{FECHA.format(Instant.parse(r.fechaHora())),
            r.dispositivoNombre(), strategyName(r.estrategia()),
            number(r.potenciaOriginal()) + " → " + number(r.potenciaFinal()) + " W", number(r.ahorroPorcentaje()) + " %"}));
        recentModel.setRowCount(0);
        history.stream().limit(3).forEach(r -> recentModel.addRow(new Object[]{r.dispositivoNombre(),
            strategyName(r.estrategia()), number(r.ahorroPorcentaje()) + " %"}));
        deviceCount.setText(String.format("%02d", devices.size()));
        simulationCount.setText(history.isEmpty() ? "—" : String.format("%02d", history.size()));
        averageSaving.setText(history.isEmpty() ? "—" : number(history.stream()
            .mapToDouble(REGISTRO::ahorroPorcentaje).average().orElse(0)) + " %");
        chart.show(history.stream().limit(5).toList().reversed());

        int selectedId = deviceChoice.getSelectedItem() instanceof DeviceOption o ? o.device().getId() : -1;
        Object power = consumption.getValue();
        deviceChoice.removeAllItems();
        devices.stream().map(DeviceOption::new).forEach(deviceChoice::addItem);
        for (int i = 0; i < devices.size(); i++) {
            if (devices.get(i).getId() == selectedId) {
                deviceChoice.setSelectedIndex(i);
                consumption.setValue(power);
            }
        }
    }

    private static String number(double value) {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(ES)).format(value);
    }

    private static String strategyName(String id) {
        return STRATEGY_NAMES.getOrDefault(id, id);
    }

    private void attempt(Action action) {
        try {
            action.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Operación no completada", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void inform(String message) {
        JOptionPane.showMessageDialog(this, message, "HelioControl", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Formulario adaptado del proyecto HelioControl_POO_Profesional. */
    private void editDevice(DISPOSITIVO original) {
        JTextField name = UiKit.field(original == null ? "" : original.getNombre());
        JTextField type = UiKit.field(original == null ? "" : original.getTipo());
        JTextField power = UiKit.field(original == null ? "" : Double.toString(original.getConsumoVatios()));
        JPanel form = new JPanel(new GridLayout(6, 1, 5, 5));
        form.setBackground(Color.WHITE);
        form.setBorder(new EmptyBorder(14, 8, 12, 8));
        form.add(UiKit.label("Nombre del dispositivo", 12, true, UiKit.TEXT));
        form.add(name);
        form.add(UiKit.label("Tipo (ej.: PC Escritorio, Laptop, Motor)", 12, true, UiKit.TEXT));
        form.add(type);
        form.add(UiKit.label("Potencia nominal (W)", 12, true, UiKit.TEXT));
        form.add(power);
        boolean[] saved = {false};
        while (!saved[0]) {
            if (JOptionPane.showConfirmDialog(this, form, original == null ? "Nuevo equipo" : "Editar equipo",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
            attempt(() -> {
                service.guardarEquipo(original == null ? null : original.getId(),
                    new EnergyService.Equipo(name.getText(), type.getText(), parsePower(power.getText())));
                saved[0] = true;
                refresh();
            });
        }
    }

    private static double parsePower(String text) {
        try {
            return Double.parseDouble(text.strip().replace(',', '.'));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("La potencia debe ser un número entre 0 y 1 000 000 W.");
        }
    }

    private DISPOSITIVO selectedDevice() {
        int row = deviceTable.getSelectedRow();
        if (row < 0) {
            inform("Selecciona primero un equipo de la tabla.");
            return null;
        }
        return devices.get(deviceTable.convertRowIndexToModel(row));
    }

    private void deleteDevice() {
        DISPOSITIVO device = selectedDevice();
        if (device == null || JOptionPane.showConfirmDialog(this, "¿Eliminar '" + device.getNombre()
                + "'?\nSus simulaciones permanecerán en el historial.", "Confirmar eliminación",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        attempt(() -> {
            service.eliminarEquipo(device.getId());
            refresh();
        });
    }

    private void runSimulation() throws Exception {
        if (!(deviceChoice.getSelectedItem() instanceof DeviceOption option)) {
            inform("Registra primero un equipo en Dispositivos.");
            return;
        }
        try {
            consumption.commitEdit();
            load.commitEdit();
            temperature.commitEdit();
        } catch (ParseException ex) {
            throw new IllegalArgumentException("Escribe valores válidos: consumo de 0 a 1 000 000 W, carga de 0 a 100 % y temperatura de -30 a 120 °C.");
        }
        REGISTRO r = service.simular(new EnergyService.Lectura(option.device().getId(), null, null,
            ((Number) consumption.getValue()).doubleValue(), ((Number) load.getValue()).doubleValue(),
            ((Number) temperature.getValue()).doubleValue()), STRATEGY_IDS[strategyChoice.getSelectedIndex()]);
        previewTitle.setText(strategyName(r.estrategia()) + " · ahorro " + number(r.ahorroPorcentaje()) + " %");
        previewValue.setText(number(r.potenciaFinal()) + " W");
        previewMessage.setText("<html><div style='width:300px'>" + escape(r.regla()) + "<br>" + escape(r.accion()) + "</div></html>");
        refresh();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /** Exportación adaptada del proyecto HelioControl_POO_Profesional. */
    private void exportCsv() {
        if (history.isEmpty()) {
            inform("El historial está vacío: no hay información para exportar.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("helio_historial.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path chosen = chooser.getSelectedFile().toPath();
        Path file = chosen.toString().toLowerCase(Locale.ROOT).endsWith(".csv")
            ? chosen : chosen.resolveSibling(chosen.getFileName() + ".csv");
        if (Files.exists(file) && JOptionPane.showConfirmDialog(this, "El archivo ya existe. ¿Deseas reemplazarlo?",
                "Confirmar", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        attempt(() -> {
            Files.writeString(file, csv(history), StandardCharsets.UTF_8);
            inform("Archivo exportado: " + file);
        });
    }

    static String csv(List<REGISTRO> records) {
        StringBuilder out = new StringBuilder("﻿ID,Fecha,Equipo,Tipo,Original W,Final W,Ahorro %,Carga %,Temperatura C,Estrategia,Regla,Accion\r\n");
        for (REGISTRO r : records) {
            out.append(java.util.stream.Stream.of(r.id(), r.fechaHora(), r.dispositivoNombre(), r.tipo(),
                    r.potenciaOriginal(), r.potenciaFinal(), r.ahorroPorcentaje(), r.carga(), r.temperatura(),
                    r.estrategia(), r.regla(), r.accion())
                .map(HelioControlFrame::cell).collect(java.util.stream.Collectors.joining(","))).append("\r\n");
        }
        return out.toString();
    }

    private static String cell(Object value) {
        String text = value.toString().replace("\r", " ").replace("\n", " ");
        // Evita que una hoja de cálculo interprete el texto como fórmula.
        if (value instanceof String && !text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0) text = "'" + text;
        return '"' + text.replace("\"", "\"\"") + '"';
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
        bottom.add(UiKit.label("●  Sistema local", 12, true, AQUA));
        bottom.add(Box.createVerticalStrut(8));
        bottom.add(UiKit.label("Proyecto POO", 11, false, new Color(160, 177, 200)));
        bottom.add(Box.createVerticalStrut(7));
        bottom.add(UiKit.label("SQLite y motor activos", 11, false, new Color(160, 177, 200)));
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
        sync.addActionListener(e -> attempt(this::refresh));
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
        p.add(UiKit.label("SIMULACIÓN ACADÉMICA · Datos guardados en SQLite local", 11, false, UiKit.MUTED), BorderLayout.WEST);
        p.add(UiKit.label("HELIOCONTROL · INTERFAZ", 10, true, UiKit.MUTED), BorderLayout.EAST);
        return p;
    }

    private JPanel summaryView() {
        JPanel p = body();
        p.add(header("Panel de indicadores", "Datos acumulados en la base SQLite local"));
        p.add(Box.createVerticalStrut(18));
        JPanel metrics = new JPanel(new GridLayout(1, 4, 14, 0));
        metrics.setOpaque(false);
        metrics.setMaximumSize(new Dimension(Integer.MAX_VALUE, 146));
        metrics.add(metric("DISPOSITIVOS", deviceCount, "Equipos registrados"));
        metrics.add(metric("SIMULACIONES", simulationCount, "Evaluaciones guardadas"));
        metrics.add(metric("AHORRO PROMEDIO", averageSaving, "Estimado por evaluación"));
        metrics.add(metric("ESTRATEGIAS", UiKit.label("03", 30, true, new Color(127, 86, 194)), "Eco · Performance · Adaptive"));
        p.add(metrics);
        p.add(Box.createVerticalStrut(19));
        JPanel horizontal = new JPanel(new GridLayout(1, 2, 16, 0));
        horizontal.setOpaque(false);
        horizontal.setMaximumSize(new Dimension(Integer.MAX_VALUE, 300));
        UiKit.Card graph = card("Comparación de potencia", "Últimas 5 simulaciones; no son mediciones reales");
        graph.add(chart, BorderLayout.CENTER);
        horizontal.add(graph);
        UiKit.Card recent = card("Actividad reciente", "Últimas evaluaciones guardadas");
        JTable recentTable = UiKit.table(recentModel);
        recent.add(new JScrollPane(recentTable), BorderLayout.CENTER);
        horizontal.add(recent);
        p.add(horizontal);
        p.add(Box.createVerticalStrut(18));
        p.add(hint("Las cifras son estimaciones de una simulación académica, no lecturas de equipos reales."));
        return p;
    }

    private JPanel deviceView() {
        JPanel p = body();
        p.add(header("Gestión de dispositivos", "Equipos guardados en el repositorio SQLite"));
        p.add(Box.createVerticalStrut(18));
        UiKit.Card card = card("Dispositivos registrados", "Inventario persistente");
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
        add.addActionListener(e -> editDevice(null));
        edit.addActionListener(e -> {
            DISPOSITIVO device = selectedDevice();
            if (device != null) editDevice(device);
        });
        delete.addActionListener(e -> deleteDevice());
        actions.add(add); actions.add(edit); actions.add(delete);
        controls.add(actions, BorderLayout.EAST);
        card.add(controls, BorderLayout.NORTH);
        JScrollPane tableScroll = new JScrollPane(deviceTable);
        tableScroll.setPreferredSize(new Dimension(650, 290));
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        card.add(tableScroll, BorderLayout.CENTER);
        p.add(card);
        p.add(Box.createVerticalStrut(18));
        p.add(hint("Las acciones Nuevo, Editar y Eliminar se guardan en SQLite. Selecciona una fila para editar o eliminar."));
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
        p.add(header("Simulador energético", "Formulario de entrada conectado al motor de estrategias"));
        p.add(Box.createVerticalStrut(18));
        JPanel layout = new JPanel(new GridLayout(1, 2, 18, 0));
        layout.setOpaque(false);
        layout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 450));
        UiKit.Card input = card("Configura la evaluación", "Parámetros de la lectura");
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
        run.addActionListener(e -> attempt(this::runSimulation));
        form.add(run);
        input.add(form, BorderLayout.CENTER);
        layout.add(input);
        UiKit.Card result = card("Resultado de la evaluación", "Potencia final estimada");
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
        panel.add(hint("Automático elige la estrategia; los valores son estimaciones, no lecturas reales."));
        result.add(panel, BorderLayout.CENTER);
        layout.add(result);
        p.add(layout);
        return p;
    }

    private JPanel historyView() {
        JPanel p = body();
        p.add(header("Historial de simulaciones", "Registros guardados por el equipo en SQLite"));
        p.add(Box.createVerticalStrut(18));
        UiKit.Card card = card("Evaluaciones anteriores", "De la más reciente a la más antigua");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton export = UiKit.button("Exportar CSV", UiKit.WHITE, UiKit.TEXT);
        export.addActionListener(e -> exportCsv());
        actions.add(export);
        card.add(actions, BorderLayout.NORTH);
        JScrollPane table = new JScrollPane(historyTable);
        table.setPreferredSize(new Dimension(730, 330));
        table.setBorder(BorderFactory.createEmptyBorder());
        card.add(table, BorderLayout.CENTER);
        p.add(card);
        p.add(Box.createVerticalStrut(18));
        p.add(hint("Cada registro conserva la lectura, la estrategia elegida, la regla aplicada y el resultado."));
        return p;
    }

    private JPanel strategyView() {
        JPanel p = body();
        p.add(header("Estrategias energéticas", "Plugins que el motor carga mediante Reflection"));
        p.add(Box.createVerticalStrut(18));
        JPanel cards = new JPanel(new GridLayout(1, 3, 14, 0));
        cards.setOpaque(false);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 270));
        cards.add(strategyCard("Eco", "Ahorro energético", "Módulo del grupo", UiKit.GREEN));
        cards.add(strategyCard("Performance", "Prioridad rendimiento", "Guillermo · Java", UiKit.BLUE));
        cards.add(strategyCard("Adaptive", "Ajuste adaptativo", "Guillermo · Scala", new Color(134, 91, 200)));
        p.add(cards);
        p.add(Box.createVerticalStrut(18));
        p.add(hint("La interfaz no contiene implementaciones de Strategy: el motor las carga según config.json."));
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

    private UiKit.Card metric(String tag, JLabel value, String detail) {
        UiKit.Card c = UiKit.card();
        c.setLayout(new BorderLayout(0, 7));
        JLabel label = UiKit.label(tag, 10, true, UiKit.MUTED);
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

    /** Compara la potencia original y la optimizada de las últimas simulaciones guardadas. */
    private static final class PowerChart extends JPanel {
        private List<REGISTRO> records = List.of();

        void show(List<REGISTRO> latest) {
            records = latest;
            repaint();
        }

        PowerChart() { setOpaque(false); setPreferredSize(new Dimension(400, 180)); }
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
            double max = Math.max(1, records.stream().mapToDouble(REGISTRO::potenciaOriginal).max().orElse(1));
            double[] a = records.stream().mapToDouble(r -> r.potenciaOriginal() / max).toArray();
            double[] b = records.stream().mapToDouble(r -> r.potenciaFinal() / max).toArray();
            for (int i = 0; i < a.length; i++) {
                int x = 30 + i * (width - 80) / 5;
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
            gg.drawString("Consumo optimizado", 165, height - 5);
            gg.dispose();
        }
    }
}
