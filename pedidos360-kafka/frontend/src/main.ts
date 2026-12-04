import { bootstrapApplication } from '@angular/platform-browser';
import { AppComponent } from './app/app.component';
import { initAuth } from './app/auth';

initAuth().then(() => bootstrapApplication(AppComponent)).catch(e => console.error(e));
