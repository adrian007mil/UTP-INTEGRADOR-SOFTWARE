package pe.edu.utp.omnimelody.inventory;

public record StockLevel(int stock, int minimo) {

    public boolean isLow() {
        return stock <= minimo;
    }
}
