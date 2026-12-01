package com.gridguard.ml;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import weka.classifiers.Evaluation;
import weka.classifiers.trees.J48;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

/** Trains a Weka J48 Decision Tree at startup and classifies grid telemetry. */
@Service
public class ThreatDetectionService {
    private static final Logger log = LoggerFactory.getLogger(ThreatDetectionService.class);

    private J48 model;
    private Instances header;
    private double accuracy;
    private String treeText = "";

    @PostConstruct
    public void train() throws Exception {
        ArrayList<Attribute> atts = new ArrayList<>();
        for (String f : TrafficGenerator.FEATURES) atts.add(new Attribute(f));
        atts.add(new Attribute("class", Arrays.asList(TrafficGenerator.LABELS)));

        Instances data = new Instances("grid-traffic", atts, 0);
        data.setClassIndex(data.numAttributes() - 1);

        Random rnd = new Random(42);
        for (String label : TrafficGenerator.LABELS) {
            for (int i = 0; i < 600; i++) {
                double[] f = TrafficGenerator.sample(label, rnd);
                double[] vals = Arrays.copyOf(f, f.length + 1);
                vals[f.length] = data.classAttribute().indexOfValue(label);
                data.add(new DenseInstance(1.0, vals));
            }
        }

        Evaluation eval = new Evaluation(data);
        eval.crossValidateModel(new J48(), data, 10, new Random(1));
        accuracy = eval.pctCorrect();

        model = new J48();
        model.buildClassifier(data);
        treeText = model.toString();
        header = new Instances(data, 0);
        log.info("J48 trained. 10-fold CV accuracy = {}%", String.format("%.2f", accuracy));
    }

    public Prediction classify(double[] features) {
        try {
            double[] vals = Arrays.copyOf(features, features.length + 1);
            Instance inst = new DenseInstance(1.0, vals);
            inst.setDataset(header);
            inst.setClassMissing();
            double[] dist = model.distributionForInstance(inst);
            int best = 0;
            for (int i = 1; i < dist.length; i++) if (dist[i] > dist[best]) best = i;
            return new Prediction(header.classAttribute().value(best), dist[best]);
        } catch (Exception e) {
            throw new IllegalStateException("Classification failed", e);
        }
    }

    public double getAccuracy() { return accuracy; }
    public String getTreeText() { return treeText; }
}
