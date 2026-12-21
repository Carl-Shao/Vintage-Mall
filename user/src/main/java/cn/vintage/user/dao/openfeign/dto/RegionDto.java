package cn.vintage.user.dao.openfeign.dto;

public record RegionDto(Long id, String name, String mergerName) {
    public String fullName() {
        return mergerName == null || mergerName.isBlank() ? name : mergerName;
    }
}
