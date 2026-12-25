package com.l1tton.dreamsmod.config;

public enum Pillar {
	PARAMS("params", "一、参数修改"),
	EVIDENCE("evidence", "二、证据隐藏");

	private final String id;
	private final String title;

	Pillar(String id, String title) {
		this.id = id;
		this.title = title;
	}

	public String id() {
		return this.id;
	}

	public String title() {
		return this.title;
	}
}
