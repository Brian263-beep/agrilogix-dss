package zw.ac.msu.gmbdss.lagged;

import weka.core.Instances;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingModel;

record LaggedPreparedData(
        PreprocessingModel preprocessing,
        Instances training,
        Instances evaluation) {
}
