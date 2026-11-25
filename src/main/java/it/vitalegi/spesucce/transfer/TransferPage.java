package it.vitalegi.spesucce.transfer;

import java.util.List;

public record TransferPage(List<Transfer> items, long total, int page, int size) {
}
