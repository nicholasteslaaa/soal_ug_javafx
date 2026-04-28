package com.ukdw.rplbo.soal_ug_javafx;

import com.ukdw.rplbo.soal_ug_javafx.data.Mahasiswa_table;
import com.ukdw.rplbo.soal_ug_javafx.data.Matakuliah_table;
import com.ukdw.rplbo.soal_ug_javafx.data.Nilai_table;
import com.ukdw.rplbo.soal_ug_javafx.entity.Mahasiswa;
import com.ukdw.rplbo.soal_ug_javafx.entity.Matakuliah;
import com.ukdw.rplbo.soal_ug_javafx.entity.Nilai;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class HelloController {
    @FXML
    private ComboBox<String> option;
    @FXML
    private TableView<Object> table;
    @FXML
    private TableColumn<Object,String> column1;
    @FXML
    private TableColumn<Object,String> column2;
    @FXML
    private TableColumn<Object,String> column3;

    @FXML
    private BarChart<String, Number> barchart;
    @FXML
    private LineChart<String, Number> linechart;
    @FXML
    private PieChart piechart;


    Mahasiswa_table mhs_table = new Mahasiswa_table();
    Matakuliah_table mtkl_table = new Matakuliah_table();
    Nilai_table nilai_table = new Nilai_table();


    public HelloController() throws SQLException {
    }

    @FXML
    public void initialize() throws SQLException {
        ObservableList<String> options = FXCollections.observableArrayList(
                "Mahasiswa",
                "Matakuliah"
        );
        option.setItems(options);
        option.setValue("Mahasiswa");

        option.valueProperty().addListener((observable, oldValue, newValue) -> {
            table.getItems().clear();

            if ("Matakuliah".equals(newValue)) {
                linechart.setVisible(true);
                column1.setText("kode_mk");
                column1.setCellValueFactory(new PropertyValueFactory<>("kode_mk"));
                column2.setText("nama");
                column2.setCellValueFactory(new PropertyValueFactory<>("nama"));


                column3.setText("sks");
                column3.setCellValueFactory(new PropertyValueFactory<>("sks"));

                table.setItems(FXCollections.observableArrayList(mtkl_table.fetch_all_matkul()));
            } else {
                linechart.setVisible(false);
                column1.setText("NIM");
                column1.setCellValueFactory(new PropertyValueFactory<>("NIM"));
                column2.setText("nama");
                column2.setCellValueFactory(new PropertyValueFactory<>("nama"));

                column3.setText(" ");
                column3.setCellValueFactory(null);

                table.setItems(FXCollections.observableArrayList(mhs_table.fetch_all_mahasiswa()));
            }
        });

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {

                if (newSelection instanceof Mahasiswa) {
                    Mahasiswa m = (Mahasiswa) newSelection;
                    System.out.println("Clicked Mahasiswa: " + m.getNama() + " (" + m.getNIM() + ")");
                    update_barchart("nim",m.getNIM());
                    update_piechart("nim",m.getNIM());


                } else if (newSelection instanceof Matakuliah) {
                    Matakuliah m = (Matakuliah) newSelection;
                    System.out.println("Clicked Mahasiswa: " + m.getNama() + " (" + m.getKode_mk() + ")");
                    update_barchart("kode_mk",m.getKode_mk());
                    update_piechart("kode_mk",m.getKode_mk());
                    update_linechart(m.getKode_mk());
                }
            }
        });

        linechart.setVisible(false);
        column1.setText("NIM");
        column1.setCellValueFactory(new PropertyValueFactory<>("NIM"));
        column2.setText("nama");
        column2.setCellValueFactory(new PropertyValueFactory<>("nama"));
        column3.setText(" ");

        ObservableList<Object> data = FXCollections.observableArrayList(mhs_table.fetch_all_mahasiswa());
        table.setItems(data);

    }

    public void update_barchart(String target_col,String val) {
        barchart.getData().clear();
        barchart.setAnimated(true);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Distribusi Nilai: " + val);

        List<Nilai> data = nilai_table.fetch_nilai_by(target_col,val);
        int[] daftar_nilai = {0,0,0,0,0,0,0,0,0};


        for (Nilai n : data) {
            for (int i = 0; i < daftar_nilai.length; i++) {
                if (n.getNilai().equals(nilai_table.penilaian[i])) {
                    daftar_nilai[i] += 1;
                }
            }
        }

        for (int i = 0; i < daftar_nilai.length; i++) {
            String gradeLabel = nilai_table.penilaian[i];
            int count = daftar_nilai[i];

            series.getData().add(new XYChart.Data<>(gradeLabel, count));
        }

        // 3. Push the series to the chart
        barchart.getData().add(series);
    }

    public void update_linechart(String kode_mk) {
        linechart.getData().clear();
        linechart.setAnimated(false);

        List<Nilai> data = nilai_table.fetch_nilai_by("kode_mk", kode_mk);

        List<Integer> angkatan = new ArrayList<>();
        List<Double> total_nilai = new ArrayList<>();
        List<Integer> jumlah_mhs = new ArrayList<>(); // Track count per batch

        for (Nilai n : data) {
            int angkatan_tmp = mhs_table.fetch_mahasiswa_by_nim(n.getNIM()).getAngkatan();
            double currentNilai = n.get_converted_nilai();

            if (!angkatan.contains(angkatan_tmp)) {
                // First time seeing this batch
                angkatan.add(angkatan_tmp);
                total_nilai.add(currentNilai);
                jumlah_mhs.add(1);
            } else {
                // Batch already exists, update sum and increment count
                int idx = angkatan.indexOf(angkatan_tmp);

                double newSum = total_nilai.get(idx) + currentNilai;
                total_nilai.set(idx, newSum);

                int newCount = jumlah_mhs.get(idx) + 1;
                jumlah_mhs.set(idx, newCount);
            }
        }

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Rata-rata Nilai: " + kode_mk);

        for (int i = 0; i < angkatan.size(); i++) {
            String xLabel = String.valueOf(angkatan.get(i));

            // Calculate Mean: Total / Count
            double mean = total_nilai.get(i) / jumlah_mhs.get(i);

            series.getData().add(new XYChart.Data<>(xLabel, mean));
        }

        linechart.getData().add(series);
    }

    public void update_piechart(String target_col, String val) {
        piechart.getData().clear();
        piechart.setAnimated(false);

        List<Nilai> data = nilai_table.fetch_nilai_by(target_col, val);
        int[] daftar_nilai = {0, 0, 0, 0, 0, 0, 0, 0, 0};

        for (Nilai n : data) {
            for (int i = 0; i < daftar_nilai.length; i++) {
                if (n.getNilai().equals(nilai_table.penilaian[i])) {
                    daftar_nilai[i] += 1;
                }
            }
        }

        for (int i = 0; i < daftar_nilai.length; i++) {
            int count = daftar_nilai[i];
            if (count > 0) { // Only add slices that actually have data
                String gradeLabel = nilai_table.penilaian[i];
                piechart.getData().add(new PieChart.Data(gradeLabel + " (" + count + ")", count));
            }
        }

    }
}
