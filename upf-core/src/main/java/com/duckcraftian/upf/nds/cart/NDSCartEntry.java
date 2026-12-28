package com.duckcraftian.upf.nds.cart;

public record NDSCartEntry(String name, int id, long offset, long size, boolean isDir) {
}