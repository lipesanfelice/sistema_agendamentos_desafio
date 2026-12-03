import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withFetch } from '@angular/common/http';
import localePt from '@angular/common/locales/pt';
import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import Aura from '@primeuix/themes/aura';
import { providePrimeNG } from 'primeng/config';

import { PRIMENG_PT_BR } from './primeng-pt-br';

// Formatos de data do Angular (DatePipe) em português.
registerLocaleData(localePt, 'pt-BR');

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideHttpClient(withFetch()),
    { provide: LOCALE_ID, useValue: 'pt-BR' },
    // Modo escuro quando o <html> tem a classe tema-escuro (ver TemaService).
    providePrimeNG({ theme: { preset: Aura, options: { darkModeSelector: '.tema-escuro' } }, translation: PRIMENG_PT_BR }),
  ],
};
