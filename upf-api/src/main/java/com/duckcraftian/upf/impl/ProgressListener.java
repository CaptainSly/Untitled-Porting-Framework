package com.duckcraftian.upf.impl;

@FunctionalInterface
public interface ProgressListener {

    void onProgress(int fileNumber, int fileCount, String fileName);

}