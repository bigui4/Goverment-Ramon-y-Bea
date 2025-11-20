package model.data.goverment;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;

import model.data.being.AdultBehaviour;
import model.data.being.Being;

public class Goverment {
	private int initialPopulation = 10;
	private PropertyChangeListener adultChangeListener, ancientChangeListener;
	// PAyDay
	
	private LinkedList<LinkedList<Being>> poblacion = new LinkedList<>();
	private LinkedList<Being> youngs;
	// esto es sustituido
	private final int produccionPorTrabajador = 400;
	private long produccionSolicitada;
	private long capital = 0;
	private LinkedList<Being> ancianos;
	// sutituyen a adultos
	private LinkedList<Being> adults;
	private LinkedList<Being> trabajadores;
	private LinkedList<Being> parados;
	//añadidos
	int salario;
	int numMuertos;
	LinkedList<Long> resultadoDemandaPorPeriodo = new LinkedList<>();
	
	
	public Goverment(int initialPopulation) {
		this.initialPopulation = initialPopulation;
		prepareState(initialPopulation);
	}

	public Goverment(int initialPopulation, int lifeExpenctacy) {
		this.initialPopulation = initialPopulation;
		prepareState(initialPopulation, lifeExpenctacy);
	}

	public Goverment() {
		super();
		prepareState(initialPopulation);

	}

	// funciones a realizar
	public void gestionarPeriodo(float incremento) {
		cerrarPeriodoAnterior();
		abrirPeriodoActual(incremento);
	}

	private void abrirPeriodoActual(float incremento) {
		produccionSolicitada = calculaDemanda(incremento);
		long diferencia = produccionSolicitada - calcularProduccionTotal();
		calculaDemandaPotencial();
		gestionEmpleados(diferencia);
		gestionNacimientos();
	}

	/**
	 * Calculamos si se suple la demanda potencial y guardamos en 
	 * la lista la diferencia potencial que obtenemos para comparar más adelante
	 */
	private void calculaDemandaPotencial() {
		long diferenciaPotencial = produccionSolicitada - calcularProduccionPotencial();
		resultadoDemandaPorPeriodo.add(diferenciaPotencial);
	}
	
	/**
	 * Como guardamos los periodos en una lista,
	 * creamos este método para poder calcular la media 
	 * en función de los periodos que se soliciten.
	 * @param periodos
	 * @return
	 */
	private long demandaUltimosPeriodos(int periodos) {
		int periodosTotales = resultadoDemandaPorPeriodo.size();
		long sumaDemanda = 0;
		for(int i = periodosTotales-periodos; i<periodosTotales; i++) {
			long demanda = resultadoDemandaPorPeriodo.get(i);
			sumaDemanda += demanda;
		}
		long media = sumaDemanda/periodos;
		
		return media;
	}
	
	/**
	 * Los nacimientos los gestionamos de la siguiente manera: primero igualamos
	 * los nacimientos al número de muertes, después guardamos el último dato de
	 * la lista que creamos anteriormente como demandaActual, establecemos el numero
	 * de periodos y comprobamos si la demanda actual es mayor de 0
	 * 
	 * Si es mayor de 0 significa que nos estan pidiendo más de lo que podemos producir,
	 * entonces hay que aumentar los nacimientos, y los aumentamos calculando un porcentaje
	 * en función de la diferencia existente entre la demanda actual y la demanda media de
	 * los últimos periodos. Por el contrario si hay que disminuir los nacimientos, realizamos
	 * los cálculos con n/2 periodos.
	 */
	private void gestionNacimientos() {
		int numNacimientos = numMuertos;
		long demandaActual = resultadoDemandaPorPeriodo.getLast();
		int numPeriodos= 4;
		
		if (demandaActual > 0) {
			long mediaDemanda = demandaUltimosPeriodos(numPeriodos);
			long porcentajeNacimientos = ((demandaActual - mediaDemanda)/mediaDemanda)/100;
			numNacimientos = (int) Math.ceil(numNacimientos * (int)(porcentajeNacimientos+1));
		}else {
			long mediaDemanda = demandaUltimosPeriodos(numPeriodos/2);
			long porcentajeNacimientos = ((demandaActual - mediaDemanda)/mediaDemanda)/100;
			numNacimientos = (int) Math.ceil(numNacimientos * (int)(porcentajeNacimientos+1));
		}
		for (int i =0; i<numNacimientos; i++) {
			Being nuevoBeing = new Being();
			youngs.add(nuevoBeing);
		}
	}

	/**
	 * La gestión de los empleados es parecida, calculamos cuántos activos necesitamos
	 * diviendiendo la diferencia entre lo que produce cada trabajador y lo casteamos 
	 * a entero para que redondee hacia arriba. Así si es un número negativo sabemos
	 * que tenemos que despedir trabajadores porque estaríamos produciendo de más y si es
	 * positivo deberíamos contratar. Siempre y cuando las listas de parados y trabajadores
	 * no estén vacías
	 * @param diferencia
	 */
	private void gestionEmpleados(long diferencia) {
		int activos = (int)diferencia / produccionPorTrabajador;
		if(diferencia < 0) {
			if(activos<0) {
				for (int i = 0; i>=activos && !trabajadores.isEmpty(); i--) {
					Being despedido = trabajadores.removeFirst();
					parados.add(despedido);
				}
			}
		}else {
			if(activos>0) {
				for (int i = 0; i<=activos && !parados.isEmpty(); i++) {
					Being contratado = parados.removeFirst();
					trabajadores.add(contratado);
				}
			}
		}
	}

	private long calculaDemanda(float incremento) {
		return this.produccionSolicitada * (long)(incremento/100 +1);
	}

	private void cerrarPeriodoAnterior() {
		pagarPoblacion();
		envejecerPoblacion();
		enterrarMuertos();
	}

	/**
	 * En este método añadimos a la clase un atributo salario que luego
	 * lo dejamos olvidada :( lo que pensamos hacer aquí era alimentar a
	 * la población porque vimos que el método live de Being además de 
	 * alimentarlos los envejece, pero claro, necesitaba de un 
	 * parámetro salario. La idea era intentar conseguir ese salario después 
	 * cuando calculásemos cuánto pagar a cada uno.
	 */
	private void envejecerPoblacion() {
		poblacion.forEach(lista -> lista.stream()
				.forEach(being -> being.live(salario)));
	}
	
	/**
	 * Para ver cuántos muertos existían, fuimos recorriendo la lista de
	 * población preguntando si estaban vivos, no caímos en el observer.
	 * Si no estaban vivos los metíamos en una nueva lista y guardamos su
	 * tamaño en un atributo numMuertos.
	 * Después, como los ahorros de los adultos nos interesaba, recorrimos
	 * su lista para intentar obtener sus ahorros si morían.
	 * Después, sumamos ese ahorro al capital del gobierno
	 */
	private void enterrarMuertos() {
		LinkedList<Being> muertos = new LinkedList<>();
		muertos = poblacion.stream()
				.flatMap(lista -> lista.stream()
						.filter(b -> !b.isAlive()))
				.collect(Collectors.toCollection(LinkedList::new));
		
		numMuertos = muertos.size();
		
		ArrayList<AdultBehaviour> adultosMuertos = muertos.stream()
				.map(Being::getBehaviour)
				.filter(b -> b instanceof AdultBehaviour)
				.map(b -> (AdultBehaviour)b)
				.collect(Collectors.toCollection(ArrayList::new));
		
		adultosMuertos.stream()
		.filter(adulto -> adulto.getSavings() > 0)
		.forEach(adulto -> capital+=adulto.getSavings());
	}
	
	private void pagarPoblacion() {
		capital += calcularProduccionTotal();
		long pagoParados = pagarAParados();
		capital -= pagoParados;
		pagarATrabajadores();
		pagoAMenores();
		pagoAAncianos();
	}

	private int calcularProduccionTotal() {
		return trabajadores.size() * produccionPorTrabajador;
	}
	
	private int calcularProduccionPotencial() {
		return adults.size()*produccionPorTrabajador;
	}

	/**
	 * Para ver cuánto tenía que pagar el gobierno para tener a
	 * todos sus ciudadanos bien sanos y contentos creamos este método
	 * que va recorriendo cada lista para ver cuánto tiene que pagar
	 * para tener a todos con su NV a 100, y con este presupuesto
	 * compararemos el capital.
	 * @return
	 */
	private long calculaPresupuesto() {
		long NVtotal = 0;
		
		NVtotal += youngs.stream()
				.mapToLong(being -> being.getVitalNecesity())
				.sum();
		
		NVtotal += ancianos.stream()
				.mapToLong(being -> being.getVitalNecesity())
				.sum();
		
		NVtotal += trabajadores.stream()
				.mapToLong(being -> being.getVitalNecesity()*2)
				.sum();
		//Aquí no recorremos la lista porque al parado no se le toca independientemente del presupuesto
		NVtotal += pagarAParados();
		
		return NVtotal;
	}
	
	/**
	 * pagarATrabajadores, pagoAAncianos y pagoAMenores los tres hacen
	 * básicamente lo mismo. Vamos viendo si el presupuesto supera el capital, y
	 * si lo supera, vamos rebajándole de 5 en 5 lo que se le daría para satisfacer
	 * su necesidad vital hasta que el presupuesto no supere al capital, o hasta
	 * que llegue al máximo que se puede rebajar su NV.
	 * La idea era hacerlo así para que cuando se llegase a un superávit, no
	 * hubiese que recalcular de nuevo.
	 * Después pagamos a cada parte de la población y restamos el coste al capital
	 */
	private void pagarATrabajadores() {
		long presupuesto = calculaPresupuesto();
		long costeAdultos;
		if(presupuesto>capital) {
			int rebajaSalario = 0;
			do {
				rebajaSalario +=5;
				long presupuestoResta = trabajadores.stream().mapToLong(t -> 5).sum();
				presupuesto -= presupuestoResta;
			}while(presupuesto>capital || rebajaSalario !=100);
			long rebaja = rebajaSalario;
			costeAdultos = trabajadores.stream().mapToLong(being -> (being.getVitalNecesity()*2 - rebaja)).sum();
		}else {
			costeAdultos = trabajadores.stream().mapToLong(b -> b.getVitalNecesity()*2).sum();
		}
		capital -=costeAdultos;
	}

	private void pagoAAncianos() {
		long presupuesto = calculaPresupuesto();
		long costeAncianos;
		if(presupuesto>capital) {
			int rebajaNV = 0;
			do {
				youngs.stream().mapToLong(being-> being.getVitalNecesity()-5);
				rebajaNV +=5;
				long presupuestoResta = youngs.stream().mapToLong(being -> 5).sum();
				presupuesto -= presupuestoResta;
			}while(presupuesto>capital || rebajaNV != 30);
			costeAncianos = ancianos.stream()
					.mapToLong(being -> being.getVitalNecesity())
					.sum();
		}else {
			costeAncianos = ancianos.stream()
					.mapToLong(being -> being.getVitalNecesity())
					.sum();
		}
		capital -= costeAncianos;
	}

	private void pagoAMenores() {
		long presupuesto = calculaPresupuesto();
		long costeMenores;
		if(presupuesto>capital) {
			int rebajaNV = 0;
			do {
				youngs.stream().mapToLong(being-> being.getVitalNecesity()-5);
				rebajaNV +=5;
				long presupuestoResta = youngs.stream().mapToLong(being -> 5).sum();
				presupuesto -= presupuestoResta;
			}while(presupuesto>capital || rebajaNV != 45);
			costeMenores = youngs.stream().mapToLong(being-> being.getVitalNecesity()).sum();
		}else{ 
			costeMenores = youngs.stream()
			.mapToLong(being -> being.getVitalNecesity())
			.sum();
		}
		capital -= costeMenores;

	}

	/**
	 * En este grupo de población filtramos por aquellos que tengan
	 * menos de 100 de ahorro, y el gobierno le pone el resto.
	 * @return
	 */
	private long pagarAParados() {
		long pagarParados = 0;
		pagarParados =parados.stream()
				.map(Being::getBehaviour)
				.filter(b -> b instanceof AdultBehaviour)
				.map(b -> (AdultBehaviour)b)
				.filter(b-> b.getSavings()<100)
				.mapToLong(b -> 100 - b.getSavings())
				.sum();
		capital -= pagarParados;
		return pagarParados;
	}

	// payday
	public LinkedList<Being> getYoungs() {
		return youngs;
	}

	public LinkedList<Being> getAncients() {
		return ancianos;
	}
	//PayDay
	

	

	private void createListeners() {
		adultChangeListener = (being) -> {
			applyLambda(being, youngs, adults);
		};
		ancientChangeListener = (being) -> {
			applyLambda(being, adults, ancianos);
		};
	}

	private void applyLambda(PropertyChangeEvent being, List<Being> source, List<Being> destination) {
		Being remove = source.remove(source.indexOf(being.getNewValue()));
		destination.add(remove);
	}

	private void prepareState(int initialPop) {
		createLists();
		createListeners();
		raisePopulation(initialPop);
	}

	private void prepareState(int initialPop, int lifeExpenctacy) {
		createLists();
		createListeners();
		raisePopulation(initialPop, lifeExpenctacy);
	}

	private void createLists() {
		youngs = new LinkedList<>();
		ancianos = new LinkedList<>();
		poblacion = new LinkedList();
		adults = new LinkedList<>();
		poblacion.add(youngs);
		poblacion.add(adults);
		poblacion.add(ancianos);
		parados=new LinkedList<>();
		trabajadores=new LinkedList<>();
	}

	private void raisePopulation(int initialPopulation, int lifeExpenctancy) {
		for (int i = 0; i < initialPopulation; i++) {
			Being e = new Being(lifeExpenctancy);
			e.addAdultPropertyChangeListener(adultChangeListener);
			e.addAncientPropertyChangeListener(ancientChangeListener);
			youngs.add(e);
		}
	}

	private void raisePopulation(int initialPopulation) {
		for (int i = 0; i < initialPopulation; i++) {
			Being e = new Being();
			e.addAdultPropertyChangeListener(adultChangeListener);
			e.addAncientPropertyChangeListener(ancientChangeListener);
			youngs.add(e);
		}
	}

	public void developWorld(int years) {
		for (int i = 0; i < years; i++) {
			feed();
			bury();
		}
	}

	private void bury() {
		// sacar a los muertos
		poblacion.forEach(list -> list.removeIf(being -> !being.isAlive()));
	}

	// Resulta que un problema d e los streams es que no podemos borrar en una
	// coleccion mientras se
	// recorre.
	private void iterateCollectionForLiving(LinkedList<Being> colection) {
		LinkedList<Being> others = (LinkedList<Being>) colection.clone();
		for (Iterator<Being> iterator = others.iterator(); iterator.hasNext();) {
			Being being = (Being) iterator.next();
			being.live(being.getVitalNecesity());
		}
	}

	private void feed() {
		iterateCollectionForLiving(youngs);
		iterateCollectionForLiving(adults);
		iterateCollectionForLiving(ancianos);
	}

	public LinkedList<Being> getAdults() {
		return adults;
	}

}
