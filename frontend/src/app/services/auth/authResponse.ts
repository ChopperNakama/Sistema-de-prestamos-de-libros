export interface AuthResponse {
  token: string | null;
  requiresTwoFactor: boolean;
  message: string;
}


