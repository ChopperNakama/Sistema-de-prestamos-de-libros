export interface Book {
  idLibro?: number;
  titulo: string;
  autor?: string;
  editorial?: string;
  anio?: number | null;
  isbn?: string;
  categoria?: string;
  precio?: number | null;
  disponible?: boolean;
  copiasTotales?: number;
  copiasDisponibles?: number;
  codigoBarrasDisponible?: string;
  imagenUrl?: string;
}

export interface Ejemplar {
  idEjemplar: number;
  idLibro: number;
  codigoBarras: string;
  estado: string;
  ubicacion?: string;
}


