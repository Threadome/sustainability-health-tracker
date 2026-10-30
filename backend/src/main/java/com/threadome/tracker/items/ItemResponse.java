package com.threadome.tracker.items;

import java.util.List;

public record ItemResponse(String status, List<MaterialEntry> materials, double total) {
}