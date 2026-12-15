# Hipotesis del incidente

Se evidencia en los logs que las consultas en la bd están tardando considerablemente ya que  
 no están optimizadas y son bastante constosas ,el pool de conexion a la bd 
es de solo 20 conexiones aunque escala a 60 no es suficiente debido a la concurrencia de la API 
y lo que ocasiona es una saturación en la bd.
RIPI con latencia de 2 y 5 segundos 

Recomendaciones: Optimizar las consultas a la bd, limitar el pool de conexiones por usuario