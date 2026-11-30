package org.example.houserentalsystem.controller;

/** 需要重新拉取数据的页面。主界面切换到该页签时调用。 */
public interface Refreshable {

    void refresh();
}