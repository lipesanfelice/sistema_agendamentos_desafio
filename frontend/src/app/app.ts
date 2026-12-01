import { Component } from '@angular/core';

import { AgendaDoDiaComponent } from './agenda/agenda-do-dia.component';

/** Uma tela só: a agenda do dia. */
@Component({
  selector: 'app-root',
  imports: [AgendaDoDiaComponent],
  template: '<app-agenda-do-dia />',
})
export class App {}
