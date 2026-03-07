package com.example.fleetvision.ui.transform;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class TransformViewModel extends ViewModel {

    private final MutableLiveData<Float> ear = new MutableLiveData<>();
    private final MutableLiveData<Float> mouthRatio = new MutableLiveData<>();

    public LiveData<Float> getEar() {
        return ear;
    }

    public void setEar(float value) {
        ear.postValue(value);
    }

    public LiveData<Float> getMouthRatio() {
        return mouthRatio;
    }

    public void setMouthRatio(float value) {
        mouthRatio.postValue(value);
    }
}