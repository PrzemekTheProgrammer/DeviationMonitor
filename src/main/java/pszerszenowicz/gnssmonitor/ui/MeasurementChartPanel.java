package pszerszenowicz.gnssmonitor.ui;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import pszerszenowicz.gnssmonitor.monitoring.MeasurementSample;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.util.IntSummaryStatistics;
import java.util.Locale;

public class MeasurementChartPanel extends JPanel {

    private final XYSeries deviationSeries =
            new XYSeries("PositionDeviationIndicator", false, false);
    private final XYSeries jamSeries =
            new XYSeries("jamInd", false, false);

    private IntSummaryStatistics deviationStats = new IntSummaryStatistics();
    private IntSummaryStatistics jamStats = new IntSummaryStatistics();

    private final JLabel deviationLabel = new JLabel();
    private final JLabel jamLabel = new JLabel();

    public MeasurementChartPanel() {
        super(new BorderLayout());

        XYSeriesCollection dataset = new XYSeriesCollection();
        dataset.addSeries(deviationSeries);
        dataset.addSeries(jamSeries);

        JFreeChart chart = ChartFactory.createXYLineChart(
                "Wskaźniki dla kolejnych próbek",
                "Numer próbki",
                "Wartość wskaźnika",
                dataset
        );

        XYPlot plot = chart.getXYPlot();
        NumberAxis xAxis = (NumberAxis) plot.getDomainAxis();
        xAxis.setStandardTickUnits(NumberAxis.createIntegerTickUnits());
        xAxis.setAutoRangeIncludesZero(false);
        plot.getRangeAxis().setRange(-1, 256);

        // Punkty pozwalają dostrzec również pojedyncze odczyty między lukami.
        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer(true, true);
        renderer.setDefaultShape(new Ellipse2D.Double(-2, -2, 4, 4));
        plot.setRenderer(renderer);

        JPanel summary = new JPanel(new GridLayout(2, 1));
        summary.setBorder(BorderFactory.createEmptyBorder(5, 10, 8, 10));
        summary.add(deviationLabel);
        summary.add(jamLabel);

        add(new ChartPanel(chart), BorderLayout.CENTER);
        add(summary, BorderLayout.SOUTH);
        refreshLabels();
    }

    public void addSample(MeasurementSample sample) {
        Number x = sample.sampleNumber();
        Integer deviation = sample.positionDeviationIndicator();
        Integer jam = sample.jamInd();

        deviationSeries.add(x, deviation);
        jamSeries.add(x, jam);

        if (deviation != null) {
            deviationStats.accept(deviation);
        }
        if (jam != null) {
            jamStats.accept(jam);
        }

        refreshLabels();
    }

    public void clear() {
        deviationSeries.clear();
        jamSeries.clear();
        deviationStats = new IntSummaryStatistics();
        jamStats = new IntSummaryStatistics();
        refreshLabels();
    }

    private void refreshLabels() {
        deviationLabel.setText(describe("PositionDeviationIndicator", deviationStats));
        jamLabel.setText(describe("jamInd", jamStats));
    }

    private static String describe(String name, IntSummaryStatistics stats) {
        if (stats.getCount() == 0) {
            return name + " — brak odczytów";
        }

        return String.format(
                Locale.getDefault(),
                "%s   |   odczyty: %d   |   min: %d   |   średnia: %.2f   |   max: %d",
                name, stats.getCount(), stats.getMin(), stats.getAverage(), stats.getMax()
        );
    }
}