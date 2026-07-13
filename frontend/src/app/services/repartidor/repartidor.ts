export interface RepartidorDelivery {
  idDelivery: number;
  idPrestamo: number;
  idEjemplar?: number;
  usuario: string;
  telefono?: string;
  titulo: string;
  codigoBarras: string;
  direccion: string;
  referencia?: string;
  distrito: string;
  ciudad: string;
  fechaEntrega?: string;
  estado: string;
  repartidor?: string;
}

export interface RepartidorEstado {
  idRepartidor: number;
  estadoOperativo: string;
  fechaEstadoOperativo?: string;
  entregasPendientes: number;
  entregasEnRuta: number;
}
