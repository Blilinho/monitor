package br.unitins.top1.dto;

import br.unitins.top1.model.Monitor;

public record StoreProductDTO(Long id, String name, Double price, Double screenSize, String panel, String brand) {

    public static StoreProductDTO from(Monitor monitor) {
        return new StoreProductDTO(
                monitor.getId(), monitor.getName(), monitor.getPrice(), monitor.getScreenSize(),
                monitor.getPanelType() == null ? null : monitor.getPanelType().getName(),
                monitor.getBrand().getName());
    }
}
