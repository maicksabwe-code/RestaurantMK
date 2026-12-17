package com.example.restaurantmk

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.restaurantmk.ui.theme.RestaurantMKTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject


data class Repas(
    val nom: String,
    val categorie: String,
    val prix: Int,
    val description: String,
    val image: Int = 0,
    val imageUrl: String = "",
    val id: String = "",
    val imageKey: String = ""
)

data class ArticlePanier(
    val repas: Repas,
    val quantite: Int
)

data class Commande(
    val articles: List<ArticlePanier>,
    val montantTotal: Int,
    val statut: String,
    val date: String,
    val id: String = "",
    val nomClient: String = "",
    val telephoneClient: String = "",
    val emailClient: String = "",
    val clientId: String = "",
    val tableClient: String = ""
)

data class NotificationClient(
    val id: String,
    val userId: String,
    val commandeId: String,
    val titre: String,
    val message: String,
    val lu: Boolean
)

fun convertirDocumentEnCommande(
    document: com.google.firebase.firestore.DocumentSnapshot
): Commande {

    val articlesFirestore =
        document.get("articles") as? List<*> ?: emptyList<Any>()

    val articles = articlesFirestore.mapNotNull { element ->

        val donnees = element as? Map<*, *> ?: return@mapNotNull null

        val nom = donnees["nom"] as? String ?: ""
        val categorie = donnees["categorie"] as? String ?: ""
        val prix = (donnees["prix"] as? Number)?.toInt() ?: 0
        val quantite = (donnees["quantite"] as? Number)?.toInt() ?: 0
        val imageUrl = donnees["imageUrl"] as? String ?: ""

        ArticlePanier(
            repas = Repas(
                nom = nom,
                categorie = categorie,
                prix = prix,
                description = "",
                image = 0,
                imageUrl = imageUrl
            ),
            quantite = quantite
        )
    }

    return Commande(
        id = document.id,
        articles = articles,
        montantTotal = (document.get("montantTotal") as? Number)?.toInt() ?: 0,
        statut = document.getString("statut") ?: "En attente",
        date = document.getString("date") ?: "",
        nomClient = document.getString("nomClient") ?: "",
        telephoneClient = document.getString("telephoneClient") ?: "",
        emailClient = document.getString("emailClient") ?: "",
        clientId = document.getString("clientId") ?: "",
        tableClient = document.getString("tableClient") ?: ""
    )
}


val listeRepas = listOf(
    Repas(
        "Poulet braisé",
        "Plats",
        12,
        "Un délicieux poulet braisé, préparé avec des épices et accompagné selon votre choix.",
        R.drawable.poulet_braisser,
        imageKey = "poulet_braisser"
    ),
    Repas(
        "Poisson grillé",
        "Plats",
        10,
        "Un poisson frais grillé et assaisonné pour vous offrir une saveur exceptionnelle.",
        R.drawable.poisson_griller,
        imageKey = "poisson_griller"
    ),
    Repas(
        "Jus naturel",
        "Boissons",
        3,
        "Un jus naturel rafraîchissant, préparé avec des fruits frais.",
        R.drawable.jus_naturel,
        imageKey = "jus_naturel"
    ),
    Repas(
        "Gâteau",
        "Desserts",
        5,
        "Un délicieux gâteau pour terminer votre repas en beauté.",
        R.drawable.gateaux,
        imageKey = "gateaux"
    )
)

fun obtenirImageLocale(imageKey: String): Int {
    return when (imageKey) {
        "poulet_braisser" -> R.drawable.poulet_braisser
        "poisson_griller" -> R.drawable.poisson_griller
        "jus_naturel" -> R.drawable.jus_naturel
        "gateaux" -> R.drawable.gateaux
        else -> 0
    }
}

/** Initialise une seule fois les quatre plats de départ sans écraser les plats existants. */
fun initialiserPlatsParDefaut(db: FirebaseFirestore) {
    val collection = db.collection("plats")
    val identifiantMigration = "_migration_plats_par_defaut_v1"

    collection.document(identifiantMigration).get()
        .addOnSuccessListener { marqueur ->
            if (!marqueur.exists()) {
                collection.get().addOnSuccessListener { resultat ->
                    val nomsExistants = resultat.documents.mapNotNull { it.getString("nom") }.toSet()
                    val lot = db.batch()

                    listeRepas.filter { it.nom !in nomsExistants }.forEach { repas ->
                        val donnees = hashMapOf(
                            "nom" to repas.nom,
                            "categorie" to repas.categorie,
                            "prix" to repas.prix,
                            "description" to repas.description,
                            "imageUrl" to "",
                            "imageKey" to repas.imageKey,
                            "dateModification" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                        lot.set(collection.document("defaut_${repas.imageKey}"), donnees)
                    }

                    lot.set(
                        collection.document(identifiantMigration),
                        mapOf(
                            "type" to "migration_plats_par_defaut",
                            "terminee" to true,
                            "dateModification" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                    )
                    lot.commit()
                }
            }
        }
}

/** Envoie une image vers Cloudinary avec le preset non signé du projet. */
fun televerserImageCloudinary(
    context: Context,
    uri: Uri,
    onResultat: (String?, String?) -> Unit
) {
    Thread {
        var connexion: HttpURLConnection? = null
        try {
            val cloudName = "hzva4qda"
            val preset = "restaurant_mk_plats"
            val boundary = "----RestaurantMK${System.currentTimeMillis()}"
            val nomChampFichier = "file"
            val endpoint = URL("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
            connexion = (endpoint.openConnection() as HttpURLConnection).apply {
                doOutput = true
                doInput = true
                requestMethod = "POST"
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                connectTimeout = 30000
                readTimeout = 30000
            }

            val sortie = DataOutputStream(connexion.outputStream)
            fun champ(nom: String, valeur: String) {
                sortie.writeBytes("--$boundary\r\n")
                sortie.writeBytes("Content-Disposition: form-data; name=\"$nom\"\r\n\r\n")
                sortie.writeBytes("$valeur\r\n")
            }
            champ("upload_preset", preset)
            champ("folder", "restaurant_mk/plats")

            val typeMime = context.contentResolver.getType(uri) ?: "image/jpeg"
            sortie.writeBytes("--$boundary\r\n")
            sortie.writeBytes("Content-Disposition: form-data; name=\"$nomChampFichier\"; filename=\"plat_image\"\r\n")
            sortie.writeBytes("Content-Type: $typeMime\r\n\r\n")
            val entree = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Impossible de lire l'image sélectionnée.")
            entree.use { input -> input.copyTo(sortie) }
            sortie.writeBytes("\r\n--$boundary--\r\n")
            sortie.flush()
            sortie.close()

            val code = connexion.responseCode
            val flux = if (code in 200..299) connexion.inputStream else connexion.errorStream
            val reponse = flux.bufferedReader().use { it.readText() }
            if (code in 200..299) {
                val secureUrl = JSONObject(reponse).optString("secure_url")
                if (secureUrl.isBlank()) throw IllegalStateException("Cloudinary n'a pas retourné l'URL de l'image.")
                Handler(Looper.getMainLooper()).post { onResultat(secureUrl, null) }
            } else {
                val message = try { JSONObject(reponse).optJSONObject("error")?.optString("message") } catch (_: Exception) { null }
                throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "Échec de l'envoi vers Cloudinary (code $code).")
            }
        } catch (e: Exception) {
            Handler(Looper.getMainLooper()).post {
                onResultat(null, e.localizedMessage ?: "Erreur pendant l'envoi de l'image.")
            }
        } finally {
            connexion?.disconnect()
        }
    }.start()
}


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val preferences = getSharedPreferences(
            "restaurant_mk_preferences",
            MODE_PRIVATE
        )

        setContent {
            var modeSombre by remember {
                mutableStateOf(
                    preferences.getBoolean("mode_sombre", false)
                )
            }

            RestaurantMKTheme(
                darkTheme = modeSombre,
                dynamicColor = false
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GestionAuthentification(
                        modeSombre = modeSombre,
                        onModeSombreChange = { nouveauMode ->
                            modeSombre = nouveauMode

                            preferences.edit()
                                .putBoolean("mode_sombre", nouveauMode)
                                .apply()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ImageRepas(
    repas: Repas,
    modifier: Modifier = Modifier
) {
    when {
        repas.imageUrl.isNotBlank() -> {
            coil.compose.AsyncImage(
                model = repas.imageUrl,
                contentDescription = repas.nom,
                modifier = modifier,
                contentScale = ContentScale.Crop
            )
        }

        repas.image != 0 -> {
            Image(
                painter = painterResource(id = repas.image),
                contentDescription = repas.nom,
                modifier = modifier,
                contentScale = ContentScale.Crop
            )
        }

        else -> {
            Box(
                modifier = modifier.background(Color(0xFFF3E4D8)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Restaurant,
                    contentDescription = "Image indisponible",
                    tint = Color(0xFF9B4D16),
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}
@Composable
fun GestionAuthentification(
    modeSombre: Boolean,
    onModeSombreChange: (Boolean) -> Unit
) {

    val context = LocalContext.current

    // Vérification de la session Firebase
    var estConnecte by remember {
        mutableStateOf(false)
    }

    var verificationSessionTerminee by remember {
        mutableStateOf(false)
    }

    DisposableEffect(Unit) {
        val authentification = FirebaseAuth.getInstance()

        val ecouteur = FirebaseAuth.AuthStateListener { firebaseAuth ->
            estConnecte = firebaseAuth.currentUser != null
            verificationSessionTerminee = true
        }

        authentification.addAuthStateListener(ecouteur)

        onDispose {
            authentification.removeAuthStateListener(ecouteur)
        }
    }

    var afficherInscription by remember {
        mutableStateOf(false)
    }

    var roleUtilisateur by remember {
        mutableStateOf<String?>(null)
    }

    var chargementRole by remember {
        mutableStateOf(false)
    }

    var erreurRole by remember {
        mutableStateOf<String?>(null)
    }

    var commandesAdmin by remember {
        mutableStateOf<List<Commande>>(emptyList())
    }

    var platsAdmin by remember {
        mutableStateOf<List<Repas>>(emptyList())
    }

    var erreurCommandes by remember {
        mutableStateOf<String?>(null)
    }

    // Récupération du rôle de l'utilisateur
    LaunchedEffect(estConnecte) {

        if (estConnecte) {

            val utilisateur = FirebaseAuth.getInstance().currentUser

            if (utilisateur != null) {

                chargementRole = true
                erreurRole = null
                roleUtilisateur = null

                FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(utilisateur.uid)
                    .get()
                    .addOnSuccessListener { document ->

                        chargementRole = false

                        if (document.exists()) {

                            roleUtilisateur = document
                                .getString("role")
                                ?.trim()
                                ?.lowercase()

                            if (roleUtilisateur.isNullOrBlank()) {
                                erreurRole = "Le champ role est absent ou vide dans votre profil."
                            }

                        } else {
                            erreurRole = "Profil utilisateur introuvable dans Firestore."
                        }
                    }
                    .addOnFailureListener { erreur ->

                        chargementRole = false

                        erreurRole = "Erreur de lecture : ${
                            erreur.localizedMessage ?: "Erreur inconnue"
                        }"
                    }

            } else {
                estConnecte = false
            }

        } else {

            roleUtilisateur = null
            erreurRole = null
            chargementRole = false
            commandesAdmin = emptyList()
            erreurCommandes = null
            platsAdmin = emptyList()
        }
    }

    // Écoute en temps réel des commandes pour l'administrateur
    DisposableEffect(roleUtilisateur) {

        val inscriptions = mutableListOf<com.google.firebase.firestore.ListenerRegistration>()

        if (roleUtilisateur == "admin") {

            val db = FirebaseFirestore.getInstance()

            initialiserPlatsParDefaut(db)

            inscriptions += db.collection("commandes")
                .addSnapshotListener { snapshot, erreur ->

                    if (erreur != null) {

                        erreurCommandes = erreur.localizedMessage
                            ?: "Impossible de charger les commandes."

                    } else if (snapshot != null) {

                        commandesAdmin = snapshot.documents.map {
                            convertirDocumentEnCommande(it)
                        }

                        erreurCommandes = null
                    }
                }

            inscriptions += db.collection("plats")
                .addSnapshotListener { snapshot, erreur ->

                    if (erreur == null && snapshot != null) {

                        platsAdmin = snapshot.documents.mapNotNull { doc ->

                            val nom = doc.getString("nom")
                                ?: return@mapNotNull null

                            Repas(
                                nom = nom,
                                categorie = doc.getString("categorie") ?: "Plats",
                                prix = (doc.getLong("prix") ?: 0L).toInt(),
                                description = doc.getString("description") ?: "",
                                image = obtenirImageLocale(
                                    doc.getString("imageKey") ?: ""
                                ),
                                imageUrl = doc.getString("imageUrl") ?: "",
                                id = doc.id,
                                imageKey = doc.getString("imageKey") ?: ""
                            )
                        }
                    }
                }
        }

        onDispose {
            inscriptions.forEach {
                it.remove()
            }
        }
    }

    // Affichage selon l'état de la session
    if (!verificationSessionTerminee) {

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

    } else if (estConnecte) {

        when {

            chargementRole -> {

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            erreurRole != null -> {

                val uid = FirebaseAuth.getInstance().currentUser?.uid

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {

                    Text(
                        text = erreurRole ?: "Erreur inconnue",
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(15.dp))

                    Text("UID du compte connecté :")

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(text = uid ?: "Aucun UID")
                }
            }

            roleUtilisateur == "admin" -> {

                Box(
                    modifier = Modifier.fillMaxSize()
                ) {

                    if (erreurCommandes != null) {

                        Text(
                            text = "Erreur : $erreurCommandes",
                            color = Color.Red,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    EcranAdmin(
                        modeSombre = modeSombre,
                        onModeSombreChange = onModeSombreChange,
                        commandes = commandesAdmin,
                        plats = platsAdmin,

                        onEnregistrerPlat = { plat, nouvelleImage, resultat ->

                            fun enregistrerAvecImage(
                                url: String,
                                imageKey: String
                            ) {

                                val donnees = hashMapOf(
                                    "nom" to plat.nom,
                                    "categorie" to plat.categorie,
                                    "prix" to plat.prix,
                                    "description" to plat.description,
                                    "imageUrl" to url,
                                    "imageKey" to imageKey,
                                    "dateModification" to
                                            com.google.firebase.firestore.FieldValue.serverTimestamp()
                                )

                                val collection = FirebaseFirestore
                                    .getInstance()
                                    .collection("plats")

                                val succes: () -> Unit = {
                                    resultat(true, "Plat enregistré avec succès.")
                                }

                                val echec: (Exception) -> Unit = { e ->
                                    resultat(
                                        false,
                                        e.localizedMessage ?: "Erreur Firestore."
                                    )
                                }

                                if (plat.id.isBlank()) {

                                    collection.add(donnees)
                                        .addOnSuccessListener {
                                            succes()
                                        }
                                        .addOnFailureListener {
                                            echec(it)
                                        }

                                } else {

                                    collection.document(plat.id)
                                        .set(donnees)
                                        .addOnSuccessListener {
                                            succes()
                                        }
                                        .addOnFailureListener {
                                            echec(it)
                                        }
                                }
                            }

                            if (nouvelleImage != null) {

                                televerserImageCloudinary(
                                    context,
                                    nouvelleImage
                                ) { url, erreur ->

                                    if (url != null) {
                                        enregistrerAvecImage(url, "")
                                    } else {
                                        resultat(
                                            false,
                                            erreur ?: "Échec de l'envoi de l'image."
                                        )
                                    }
                                }

                            } else if (plat.imageUrl.isNotBlank()) {

                                enregistrerAvecImage(plat.imageUrl, "")

                            } else if (plat.imageKey.isNotBlank()) {

                                enregistrerAvecImage("", plat.imageKey)

                            } else {

                                resultat(
                                    false,
                                    "Sélectionnez une image pour ce plat."
                                )
                            }
                        },

                        onSupprimerPlat = { plat ->

                            FirebaseFirestore.getInstance()
                                .collection("plats")
                                .document(plat.id)
                                .delete()
                                .addOnFailureListener { e ->

                                    android.widget.Toast.makeText(
                                        context,
                                        "Erreur : ${e.localizedMessage}",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                        },

                        onValiderCommande = { commande ->

                            if (commande.clientId.isBlank()) {

                                android.widget.Toast.makeText(
                                    context,
                                    "Impossible d'identifier le client de cette commande.",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()

                            } else {

                                val db = FirebaseFirestore.getInstance()

                                val commandeRef = db.collection("commandes")
                                    .document(commande.id)

                                val notificationRef = db.collection("notifications")
                                    .document(commande.id)

                                val lot = db.batch()

                                lot.update(commandeRef, "statut", "Validée")

                                lot.set(
                                    notificationRef,
                                    hashMapOf(
                                        "userId" to commande.clientId,
                                        "commandeId" to commande.id,
                                        "titre" to "Commande validée",
                                        "message" to "Votre commande a été validée par Restaurant MK.",
                                        "lu" to false,
                                        "dateCreation" to
                                                com.google.firebase.firestore.FieldValue.serverTimestamp()
                                    )
                                )

                                lot.commit()
                                    .addOnFailureListener { erreur ->

                                        android.widget.Toast.makeText(
                                            context,
                                            "Erreur de validation : ${erreur.localizedMessage}",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    .addOnSuccessListener {

                                        android.widget.Toast.makeText(
                                            context,
                                            "Commande validée et client notifié !",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            }
                        },

                        onSupprimerCommandes = { listeCommandes ->
                            val db = FirebaseFirestore.getInstance()
                            val lots = listeCommandes.chunked(450)

                            lots.forEach { groupe ->
                                val lotSuppression = db.batch()
                                groupe.forEach { commande ->
                                    if (commande.id.isNotBlank()) {
                                        lotSuppression.delete(
                                            db.collection("commandes").document(commande.id)
                                        )
                                    }
                                }

                                lotSuppression.commit()
                                    .addOnFailureListener { erreur ->
                                        android.widget.Toast.makeText(
                                            context,
                                            "Erreur de suppression : ${erreur.localizedMessage}",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    }
                                    .addOnSuccessListener {
                                        android.widget.Toast.makeText(
                                            context,
                                            "${groupe.size} commande(s) supprimée(s).",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            }
                        }
                    )

                    Button(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(0.75f)
                            .padding(bottom = 16.dp)
                            .height(48.dp),

                        onClick = {
                            FirebaseAuth.getInstance().signOut()
                        },

                        shape = RoundedCornerShape(12.dp),

                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD32F2F)
                        )
                    ) {

                        Text(
                            text = "Se déconnecter",
                            color = Color.White
                        )
                    }
                }
            }

            roleUtilisateur == "client" -> {

                EcranAccueil(
                    modeSombre = modeSombre,
                    onModeSombreChange = onModeSombreChange,
                    onDeconnexion = {
                        FirebaseAuth.getInstance().signOut()
                    }
                )
            }

            else -> {

                val uid = FirebaseAuth.getInstance().currentUser?.uid

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {

                    Text("Rôle utilisateur non reconnu.")

                    Spacer(Modifier.height(12.dp))

                    Text("Rôle récupéré : ${roleUtilisateur ?: "null"}")

                    Spacer(Modifier.height(8.dp))

                    Text("UID connecté : ${uid ?: "Aucun"}")
                }
            }
        }

    } else if (afficherInscription) {

        EcranInscription(
            onInscriptionReussie = {
                // FirebaseAuth détectera automatiquement la session.
            },
            onAllerConnexion = {
                afficherInscription = false
            }
        )

    } else {

        EcranConnexion(
            onConnexionReussie = {
                // FirebaseAuth détectera automatiquement la session.
            },
            onAllerInscription = {
                afficherInscription = true
            }
        )
    }
}

@Composable
fun EcranAccueil(
    modeSombre: Boolean,
    onModeSombreChange: (Boolean) -> Unit,
    onDeconnexion: () -> Unit
) {
    var recherche by remember { mutableStateOf("") }
    var categorieChoisie by remember { mutableStateOf("Tout") }
    var repasSelectionne by remember { mutableStateOf<Repas?>(null) }
    var nombreArticles by remember { mutableIntStateOf(0) }

    val panier = remember { mutableStateListOf<ArticlePanier>() }
    val historique = remember { mutableStateListOf<Commande>() }

    var onglet by remember { mutableStateOf("Accueil") }
    var nomComplet by remember { mutableStateOf("") }
    var telephone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var tableClient by remember { mutableStateOf("") }

    val favoris = remember { mutableStateListOf<Repas>() }
    val context = LocalContext.current
    val utilisateur = FirebaseAuth.getInstance().currentUser

    var platsFirestore by remember {
        mutableStateOf<List<Repas>>(emptyList())
    }

    var notificationsClient by remember {
        mutableStateOf<List<NotificationClient>>(emptyList())
    }

    val nombreNotificationsNonLues =
        notificationsClient.count { !it.lu }

    DisposableEffect(utilisateur?.uid) {
        val uid = utilisateur?.uid

        if (uid == null) {
            notificationsClient = emptyList()
            onDispose { }
        } else {
            val inscriptionNotifications =
                FirebaseFirestore.getInstance()
                    .collection("notifications")
                    .whereEqualTo("userId", uid)
                    .addSnapshotListener { snapshot, erreur ->

                        if (erreur == null && snapshot != null) {
                            notificationsClient =
                                snapshot.documents
                                    .sortedByDescending { document ->
                                        document.getTimestamp("dateCreation")
                                            ?.toDate()?.time ?: 0L
                                    }
                                    .map { document ->
                                        NotificationClient(
                                            id = document.id,
                                            userId = document.getString("userId") ?: "",
                                            commandeId = document.getString("commandeId") ?: "",
                                            titre = document.getString("titre") ?: "Notification",
                                            message = document.getString("message") ?: "",
                                            lu = document.getBoolean("lu") ?: false
                                        )
                                    }
                        }
                    }

            onDispose {
                inscriptionNotifications.remove()
            }
        }
    }

    DisposableEffect(Unit) {
        val inscriptionPlats =
            FirebaseFirestore.getInstance()
                .collection("plats")
                .addSnapshotListener { snapshot, erreur ->

                    if (erreur == null && snapshot != null) {
                        platsFirestore =
                            snapshot.documents.mapNotNull { doc ->

                                val nom = doc.getString("nom")
                                    ?: return@mapNotNull null

                                Repas(
                                    nom = nom,
                                    categorie = doc.getString("categorie") ?: "Plats",
                                    prix = (doc.getLong("prix") ?: 0L).toInt(),
                                    description = doc.getString("description") ?: "",
                                    image = obtenirImageLocale(
                                        doc.getString("imageKey") ?: ""
                                    ),
                                    imageUrl = doc.getString("imageUrl") ?: "",
                                    id = doc.id,
                                    imageKey = doc.getString("imageKey") ?: ""
                                )
                            }
                    }
                }

        onDispose {
            inscriptionPlats.remove()
        }
    }

    val listeRepasAffiches =
        if (platsFirestore.isNotEmpty()) platsFirestore else listeRepas

    LaunchedEffect(utilisateur?.uid) {
        nomComplet = ""
        telephone = ""
        email = utilisateur?.email ?: ""

        if (utilisateur != null) {
            FirebaseFirestore.getInstance()
                .collection("users")
                .document(utilisateur.uid)
                .get()
                .addOnSuccessListener { document ->

                    if (document.exists()) {
                        nomComplet = document.getString("nomComplet") ?: ""
                        telephone = document.getString("telephone") ?: ""
                        email = document.getString("email")
                            ?: (utilisateur.email ?: "")
                    }
                }
        }
    }

    if (repasSelectionne != null) {

        EcranDetails(
            repas = repasSelectionne!!,

            onRetour = {
                repasSelectionne = null
            },

            onAjouter = { quantite ->

                val index = panier.indexOfFirst {
                    it.repas == repasSelectionne!!
                }

                if (index >= 0) {
                    panier[index] = panier[index].copy(
                        quantite = panier[index].quantite + quantite
                    )
                } else {
                    panier.add(
                        ArticlePanier(
                            repas = repasSelectionne!!,
                            quantite = quantite
                        )
                    )
                }

                nombreArticles = panier.sumOf { it.quantite }
            }
        )

    } else {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {

            Box(
                modifier = Modifier.weight(1f)
            ) {

                when (onglet) {

                    "Panier" -> {

                        EcranPanier(
                            modeSombre = modeSombre,
                            panier = panier,
                            tableClient = tableClient,
                            onTableClientChange = {
                                tableClient = it
                            },

                            onSupprimer = { article ->
                                panier.remove(article)
                                nombreArticles = panier.sumOf { it.quantite }
                            },

                            onChangerQuantite = { article, nouvelleQuantite ->

                                val index = panier.indexOf(article)

                                if (index >= 0 && nouvelleQuantite >= 1) {
                                    panier[index] = article.copy(
                                        quantite = nouvelleQuantite
                                    )

                                    nombreArticles = panier.sumOf { it.quantite }
                                }
                            },

                            onConfirmer = {

                                val compteActuel =
                                    FirebaseAuth.getInstance().currentUser

                                if (compteActuel == null) {
                                    return@EcranPanier
                                }

                                if (tableClient.isBlank()) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Veuillez saisir le nom ou le numéro de votre table.",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()

                                    return@EcranPanier
                                }

                                val nouvelleCommande = Commande(
                                    articles = panier.toList(),
                                    montantTotal = panier.sumOf {
                                        it.repas.prix * it.quantite
                                    },
                                    statut = "En attente",
                                    date = java.text.SimpleDateFormat(
                                        "dd/MM/yyyy HH:mm",
                                        java.util.Locale.getDefault()
                                    ).format(java.util.Date()),
                                    tableClient = tableClient.trim()
                                )

                                val donneesCommande = hashMapOf(
                                    "clientId" to compteActuel.uid,
                                    "nomClient" to nomComplet,
                                    "telephoneClient" to telephone,
                                    "emailClient" to email,
                                    "tableClient" to tableClient.trim(),

                                    "articles" to panier.map { article ->
                                        hashMapOf(
                                            "nom" to article.repas.nom,
                                            "categorie" to article.repas.categorie,
                                            "prix" to article.repas.prix,
                                            "quantite" to article.quantite,
                                            "imageUrl" to article.repas.imageUrl
                                        )
                                    },

                                    "montantTotal" to nouvelleCommande.montantTotal,
                                    "statut" to "En attente",
                                    "date" to nouvelleCommande.date,

                                    "dateCreation" to
                                            com.google.firebase.firestore.FieldValue.serverTimestamp()
                                )

                                FirebaseFirestore.getInstance()
                                    .collection("commandes")
                                    .add(donneesCommande)
                                    .addOnSuccessListener {

                                        historique.add(nouvelleCommande)
                                        panier.clear()
                                        nombreArticles = 0
                                        tableClient = ""
                                        onglet = "Historique"
                                    }
                                    .addOnFailureListener { erreur ->

                                        android.widget.Toast.makeText(
                                            context,
                                            "Erreur d'enregistrement : ${erreur.localizedMessage}",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                    }
                            }
                        )
                    }

                    "Accueil" -> {

                        val categories = listOf(
                            "Tout",
                            "Plats",
                            "Boissons",
                            "Desserts"
                        )

                        val repasFiltres = listeRepasAffiches.filter { repas ->

                            (categorieChoisie == "Tout" ||
                                    repas.categorie == categorieChoisie) &&

                                    repas.nom.contains(
                                        recherche,
                                        ignoreCase = true
                                    )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (modeSombre)
                                        Color(0xFF121212)
                                    else
                                        Color(0xFFF8F6F3)
                                )
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                        ) {

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(15.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (modeSombre)
                                        Color(0xFF1E1E1E)
                                    else
                                        Color.White
                                ),
                                elevation = CardDefaults.cardElevation(3.dp)
                            ) {

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    Icon(
                                        imageVector = Icons.Outlined.Home,
                                        contentDescription = "Accueil",
                                        tint = Color(0xFF9B4D16),
                                        modifier = Modifier.size(28.dp)
                                    )

                                    Spacer(Modifier.width(10.dp))

                                    Text(
                                        "Accueil",
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF9B4D16),
                                        modifier = Modifier.weight(1f)
                                    )

                                    Box {

                                        IconButton(
                                            onClick = {
                                                onglet = "Notifications"
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Notifications,
                                                contentDescription = "Notifications",
                                                tint = Color(0xFF9B4D16),
                                                modifier = Modifier.size(27.dp)
                                            )
                                        }

                                        if (nombreNotificationsNonLues > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(top = 2.dp, end = 2.dp)
                                                    .size(18.dp)
                                                    .background(
                                                        Color(0xFFD32F2F),
                                                        RoundedCornerShape(50)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (
                                                        nombreNotificationsNonLues > 9
                                                    ) "9+" else
                                                        nombreNotificationsNonLues.toString(),
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(18.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Color(0xFF9B4D16),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .padding(20.dp)
                            ) {

                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    Icon(
                                        imageVector = Icons.Outlined.Restaurant,
                                        contentDescription = "Restaurant",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )

                                    Spacer(Modifier.width(10.dp))

                                    Text(
                                        "RESTAURANT MK",
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                Spacer(Modifier.height(10.dp))

                                Text(
                                    "Bienvenue chez vous !",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )

                                Spacer(Modifier.height(5.dp))

                                Text(
                                    "Découvrez nos délicieux repas et faites-vous plaisir.",
                                    fontSize = 14.sp,
                                    color = Color.White
                                )

                                Spacer(Modifier.height(15.dp))

                                Text(
                                    "Une expérience savoureuse vous attend !",
                                    fontSize = 13.sp,
                                    color = Color(0xFFFFE0C2)
                                )
                            }

                            Spacer(Modifier.height(20.dp))

                            Text(
                                "Que souhaitez-vous manger ?",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (modeSombre)
                                    Color.White
                                else
                                    Color(0xFF333333)
                            )

                            Spacer(Modifier.height(10.dp))

                            OutlinedTextField(
                                value = recherche,
                                onValueChange = {
                                    recherche = it
                                },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Outlined.Search,
                                            contentDescription = "Rechercher",
                                            tint = Color.Gray
                                        )

                                        Spacer(Modifier.width(8.dp))

                                        Text("Rechercher un repas...")
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )

                            Spacer(Modifier.height(25.dp))

                            Text(
                                "Nos catégories",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (modeSombre)
                                    Color.White
                                else
                                    Color(0xFF333333)
                            )

                            Spacer(Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.horizontalScroll(
                                    rememberScrollState()
                                ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {

                                categories.forEach { categorie ->

                                    FilterChip(
                                        selected = categorieChoisie == categorie,
                                        onClick = {
                                            categorieChoisie = categorie
                                        },
                                        label = {
                                            Text(categorie)
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF9B4D16),
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            Spacer(Modifier.height(25.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Text(
                                    "Nos repas populaires",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (modeSombre)
                                        Color.White
                                    else
                                        Color(0xFF333333)
                                )

                                Row(
                                    modifier = Modifier
                                        .background(
                                            Color(0xFFF3E4D8),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            onglet = "Panier"
                                        }
                                        .padding(
                                            horizontal = 12.dp,
                                            vertical = 8.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    Icon(
                                        Icons.Outlined.ShoppingCart,
                                        contentDescription = "Panier",
                                        tint = Color(0xFF9B4D16)
                                    )

                                    Spacer(Modifier.width(5.dp))

                                    Text(
                                        "$nombreArticles",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF9B4D16)
                                    )
                                }
                            }

                            Spacer(Modifier.height(15.dp))

                            if (repasFiltres.isEmpty()) {

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (modeSombre)
                                                Color(0xFF1E1E1E)
                                            else
                                                Color.White,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .padding(25.dp),
                                    contentAlignment = Alignment.Center
                                ) {

                                    Text(
                                        "Aucun repas trouvé.",
                                        color = Color.Gray,
                                        fontSize = 15.sp
                                    )
                                }
                            }

                            repasFiltres.forEach { repas ->

                                CarteRepas(
                                    repas = repas,
                                    estFavori = repas in favoris,
                                    modeSombre = modeSombre,

                                    onClick = {
                                        repasSelectionne = repas
                                    },

                                    onToggleFavori = {
                                        if (repas in favoris) {
                                            favoris.remove(repas)
                                        } else {
                                            favoris.add(repas)
                                        }
                                    }
                                )

                                Spacer(Modifier.height(12.dp))
                            }

                            Spacer(Modifier.height(10.dp))
                        }
                    }

                    "Notifications" -> {

                        EcranNotifications(
                            modeSombre = modeSombre,
                            notifications = notificationsClient,

                            onNotificationClick = { notification ->

                                if (!notification.lu) {
                                    FirebaseFirestore.getInstance()
                                        .collection("notifications")
                                        .document(notification.id)
                                        .update("lu", true)
                                }
                            }
                        )
                    }

                    "Favoris" -> {

                        EcranFavoris(
                            modeSombre = modeSombre,
                            favoris = favoris,
                            onRepasClick = {
                                repasSelectionne = it
                            },
                            onSupprimer = {
                                favoris.remove(it)
                            }
                        )
                    }

                    "Historique" -> {

                        EcranHistorique(
                            modeSombre = modeSombre,
                            historique = historique
                        )
                    }

                    "Profil" -> {

                        EcranProfil(
                            nomComplet = nomComplet,
                            telephone = telephone,
                            email = email,

                            // Paramètres du mode clair et sombre
                            modeSombre = modeSombre,
                            onModeSombreChange = onModeSombreChange,

                            onNomChange = {
                                nomComplet = it
                            },

                            onTelephoneChange = {
                                telephone = it
                            },

                            onEmailChange = {
                                email = it
                            },

                            onEnregistrer = { resultat ->

                                val compteActuel =
                                    FirebaseAuth.getInstance().currentUser

                                if (compteActuel == null) {

                                    resultat(
                                        false,
                                        "Utilisateur non connecté."
                                    )

                                } else {

                                    val donneesProfil = mapOf(
                                        "nomComplet" to nomComplet.trim(),
                                        "telephone" to telephone.trim(),
                                        "email" to email.trim()
                                    )

                                    FirebaseFirestore.getInstance()
                                        .collection("users")
                                        .document(compteActuel.uid)
                                        .update(donneesProfil)
                                        .addOnSuccessListener {

                                            resultat(
                                                true,
                                                "Profil modifié avec succès !"
                                            )
                                        }
                                        .addOnFailureListener { erreur ->

                                            resultat(
                                                false,
                                                erreur.localizedMessage
                                                    ?: "Erreur lors de la mise à jour du profil."
                                            )
                                        }
                                }
                            },

                            onDeconnexion = onDeconnexion
                        )
                    }
                }
            }

            MenuBas(
                modeSombre = modeSombre,
                ongletActuel = onglet,
                onOngletChange = {
                    onglet = it
                }
            )
        }
    }
}
@Composable
fun CarteRepas(
    repas: Repas,
    estFavori: Boolean,
    modeSombre: Boolean,
    onClick: () -> Unit,
    onToggleFavori: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (modeSombre) Color(0xFF252525) else Color.White
        ),
        elevation = CardDefaults.cardElevation(3.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (modeSombre) Color(0xFF444444) else Color(0xFFE8E1DB)
        )
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            ImageRepas(
                repas = repas,
                modifier = Modifier
                    .size(75.dp)
                    .clip(RoundedCornerShape(12.dp))
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(repas.nom, fontWeight = FontWeight.Bold, color = if (modeSombre) Color.White else Color(0xFF222222))
                Text(repas.categorie, color = if (modeSombre) Color.LightGray else Color.Gray)
                Text(
                    "${repas.prix} $",
                    color = Color(0xFFB45B20),
                    fontWeight = FontWeight.Bold
                )
                Text("Voir les détails →", fontSize = 12.sp, color = if (modeSombre) Color.LightGray else Color(0xFF444444))
            }

            IconButton(onClick = onToggleFavori) {
                Icon(
                    imageVector = if (estFavori) {
                        Icons.Outlined.Favorite
                    } else {
                        Icons.Outlined.FavoriteBorder
                    },
                    contentDescription = "Ajouter aux favoris",
                    tint = if (estFavori) Color(0xFFD32F2F) else if (modeSombre) Color.LightGray else Color.Gray
                )
            }
        }
    }
}

@Composable
fun EcranDetails(
    repas: Repas,
    onRetour: () -> Unit,
    onAjouter: (Int) -> Unit
) {

    var quantite by remember { mutableIntStateOf(1) }
    var ajoute by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {

        IconButton(
            onClick = onRetour,
            modifier = Modifier.size(44.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Retour"
            )
        }

        Spacer(Modifier.height(25.dp))

        ImageRepas(
            repas = repas,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(20.dp))
        )

        Spacer(Modifier.height(25.dp))

        Text(
            repas.nom,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            repas.categorie,
            color = Color.Gray
        )

        Spacer(Modifier.height(15.dp))

        Text(
            "Description",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            repas.description,
            fontSize = 16.sp,
            color = Color.DarkGray
        )

        Spacer(Modifier.height(20.dp))

        Text(
            "Prix : ${repas.prix} $",
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF9B4D16)
        )

        Spacer(Modifier.height(25.dp))

        Text(
            "Choisir la quantité",
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            OutlinedButton(
                onClick = {
                    if (quantite > 1) quantite--
                    ajoute = false
                }
            ) {
                Icon(
                    Icons.Outlined.Remove,
                    contentDescription = "Diminuer"
                )
            }

            Text(
                "$quantite",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            OutlinedButton(
                onClick = {
                    quantite++
                    ajoute = false
                }
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = "Augmenter"
                )
            }
        }

        Spacer(Modifier.height(25.dp))

        Text(
            "Total : ${repas.prix * quantite} $",
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                onAjouter(quantite)
                ajoute = true
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF9B4D16)
            )
        ) {
            Text("Ajouter au panier")
        }

        if (ajoute) {
            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Favorite,
                    contentDescription = "Confirmation",
                    tint = Color(0xFF2E7D32)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Repas ajouté au panier !",
                    color = Color(0xFF2E7D32)
                )
            }
        }
    }
}

@Composable
fun EcranNotifications(
    modeSombre: Boolean,
    notifications: List<NotificationClient>,
    onNotificationClick: (NotificationClient) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (modeSombre) Color(0xFF121212) else Color(0xFFF8F6F3))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            "Mes notifications",
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF9B4D16)
        )

        Spacer(Modifier.height(16.dp))

        if (notifications.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = if (modeSombre) Color(0xFF252525) else Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Aucune notification pour le moment.", color = if (modeSombre) Color.LightGray else Color.Gray)
                }
            }
        } else {
            notifications.forEach { notification ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clickable { onNotificationClick(notification) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (modeSombre) { if (notification.lu) Color(0xFF252525) else Color(0xFF3A2B22) } else { if (notification.lu) Color.White else Color(0xFFFFF1E6) }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = Color(0xFF9B4D16)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                notification.titre,
                                fontWeight = FontWeight.Bold,
                                color = if (modeSombre) Color.White else Color(0xFF292522)
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                notification.message,
                                color = if (modeSombre) Color(0xFFDDDDDD) else Color.DarkGray,
                                fontSize = 14.sp
                            )
                            if (!notification.lu) {
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    "Nouvelle notification • Appuyez pour marquer comme lue",
                                    color = Color(0xFF9B4D16),
                                    fontSize = 11.sp
                                )
                            }
                        }
                        if (!notification.lu) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(Color(0xFFD32F2F), RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EcranFavoris(
    modeSombre: Boolean,
    favoris: List<Repas>,
    onRepasClick: (Repas) -> Unit,
    onSupprimer: (Repas) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (modeSombre) Color(0xFF121212) else Color(0xFFF8F6F3))
            .padding(20.dp)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Color(0xFF9B4D16),
                    RoundedCornerShape(20.dp)
                )
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(55.dp)
                    .background(
                        Color.White.copy(alpha = 0.18f),
                        RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Favorite,
                    contentDescription = "Favoris",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column {
                Text(
                    "Mes favoris",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    "Vos repas préférés, réunis ici.",
                    fontSize = 12.sp,
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (modeSombre) Color(0xFF252525) else Color.White,
                    RoundedCornerShape(14.dp)
                )
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Mes plats enregistrés",
                    fontSize = 13.sp,
                    color = if (modeSombre) Color.LightGray else Color.Gray
                )

                Text(
                    "${favoris.size} repas favori(s)",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF9B4D16)
                )
            }

            Icon(
                Icons.Outlined.Favorite,
                contentDescription = "Nombre de favoris",
                tint = Color(0xFF9B4D16),
                modifier = Modifier.size(30.dp)
            )
        }

        if (favoris.isEmpty()) {

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (modeSombre) Color(0xFF252525) else Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(25.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.FavoriteBorder,
                            contentDescription = "Aucun favori",
                            tint = Color.Gray,
                            modifier = Modifier.size(48.dp)
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            "Aucun favori pour le moment",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "Ajoutez vos repas préférés depuis l'accueil pour les retrouver ici.",
                            fontSize = 13.sp,
                            color = if (modeSombre) Color.LightGray else Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

        } else {

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(Modifier.height(20.dp))

                Text(
                    "Vos repas préférés",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (modeSombre) Color.White else Color(0xFF222222)
                )

                Spacer(Modifier.height(14.dp))

                favoris.forEach { repas ->

                    CarteRepas(
                        repas = repas,
                        estFavori = true,
                        modeSombre = modeSombre,
                        onClick = { onRepasClick(repas) },
                        onToggleFavori = { onSupprimer(repas) }
                    )

                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun EcranHistorique(
    modeSombre: Boolean,
    historique: List<Commande>
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (modeSombre) Color(0xFF121212) else Color(0xFFF8F6F3))
            .padding(20.dp)
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Color(0xFF9B4D16),
                    RoundedCornerShape(20.dp)
                )
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(55.dp)
                    .background(
                        Color.White.copy(alpha = 0.18f),
                        RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.History,
                    contentDescription = "Historique",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column {
                Text(
                    "Mes commandes",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    "Retrouvez toutes vos commandes.",
                    fontSize = 12.sp,
                    color = Color.White
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (modeSombre) Color(0xFF252525) else Color.White,
                    RoundedCornerShape(14.dp)
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "Total des commandes",
                    fontSize = 13.sp,
                    color = if (modeSombre) Color.LightGray else Color.Gray
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    "${historique.size} commande(s)",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF9B4D16)
                )
            }

            Icon(
                Icons.Outlined.Receipt,
                contentDescription = "Commandes",
                tint = Color(0xFF9B4D16),
                modifier = Modifier.size(30.dp)
            )
        }

        if (historique.isEmpty()) {

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (modeSombre) Color(0xFF252525) else Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(25.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.ShoppingCart,
                            contentDescription = "Panier vide",
                            tint = Color.Gray,
                            modifier = Modifier.size(48.dp)
                        )

                        Spacer(Modifier.height(14.dp))

                        Text(
                            "Aucune commande",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "Vos commandes apparaîtront ici après confirmation.",
                            fontSize = 13.sp,
                            color = if (modeSombre) Color.LightGray else Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

        } else {

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(Modifier.height(20.dp))

                Text(
                    "Votre historique",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (modeSombre) Color.White else Color(0xFF292522)
                )

                Spacer(Modifier.height(14.dp))

                historique.forEach { commande ->

                    val couleurStatut = when (
                        commande.statut.lowercase()
                    ) {
                        "en attente" -> Color(0xFFFF9800)
                        "validée", "validee" -> Color(0xFF1976D2)
                        "en préparation", "en preparation" ->
                            Color(0xFF7B1FA2)
                        "prête", "prete", "livrée", "livree" ->
                            Color(0xFF2E7D32)
                        "annulée", "annulee" -> Color(0xFFD32F2F)
                        else -> Color.Gray
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        shape = RoundedCornerShape(18.dp),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 3.dp
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (modeSombre) Color(0xFF252525) else Color.White
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp)
                        ) {

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.Receipt,
                                        contentDescription = "Commande",
                                        tint = Color(0xFF9B4D16)
                                    )

                                    Spacer(Modifier.width(8.dp))

                                    Text(
                                        "Commande",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (modeSombre) Color.White else Color(0xFF292522)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .background(
                                            couleurStatut.copy(alpha = 0.12f),
                                            RoundedCornerShape(20.dp)
                                        )
                                        .padding(
                                            horizontal = 12.dp,
                                            vertical = 6.dp
                                        )
                                ) {
                                    Text(
                                        commande.statut,
                                        color = couleurStatut,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.CalendarToday,
                                    contentDescription = "Date",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(16.dp)
                                )

                                Spacer(Modifier.width(6.dp))

                                Text(
                                    commande.date,
                                    fontSize = 13.sp,
                                    color = if (modeSombre) Color.LightGray else Color.Gray
                                )
                            }

                            Spacer(Modifier.height(18.dp))

                            Text(
                                "Détails de la commande",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF9B4D16)
                            )

                            Spacer(Modifier.height(10.dp))

                            commande.articles.forEach { article ->

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ImageRepas(
                                        repas = article.repas,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )

                                    Spacer(Modifier.width(10.dp))

                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            article.repas.nom,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )

                                        Text(
                                            "Quantité : ${article.quantite}",
                                            fontSize = 12.sp,
                                            color = if (modeSombre) Color.LightGray else Color.Gray
                                        )
                                    }

                                    Text(
                                        "${article.repas.prix * article.quantite} $",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color(0xFF9B4D16)
                                    )
                                }
                            }

                            Spacer(Modifier.height(15.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(if (modeSombre) Color(0xFF444444) else Color(0xFFEEEEEE))
                            )

                            Spacer(Modifier.height(15.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Montant total",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "${commande.montantTotal} $",
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF9B4D16)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    "Merci d'avoir choisi Restaurant MK !",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    fontSize = 13.sp,
                    color = if (modeSombre) Color.LightGray else Color.Gray
                )

                Spacer(Modifier.height(10.dp))
            }
        }
    }
}



@Composable
fun EcranProfil(
    nomComplet: String,
    telephone: String,
    email: String,
    modeSombre: Boolean,
    onModeSombreChange: (Boolean) -> Unit,
    onNomChange: (String) -> Unit,
    onTelephoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onEnregistrer: ((Boolean, String) -> Unit) -> Unit,
    onDeconnexion: () -> Unit
) {
    var message by remember { mutableStateOf("") }
    var modeModification by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val couleurFond =
        if (modeSombre) Color(0xFF121212) else Color(0xFFF8F6F3)

    val couleurCarte =
        if (modeSombre) Color(0xFF252525) else Color.White

    val couleurTexte =
        if (modeSombre) Color.White else Color(0xFF333333)

    val couleurSecondaire =
        if (modeSombre) Color(0xFFCCCCCC) else Color(0xFF444444)

    val couleurChamp =
        if (modeSombre) Color(0xFF353535) else Color.White

    val preferences = remember {
        context.getSharedPreferences(
            "profil_restaurant_mk",
            Context.MODE_PRIVATE
        )
    }

    var photoProfil by remember {
        mutableStateOf(
            preferences.getString("photoProfil", null)?.let {
                android.net.Uri.parse(it)
            }
        )
    }

    val selecteurPhoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val imageBitmap =
                    context.contentResolver.openInputStream(uri)?.use {
                        android.graphics.BitmapFactory.decodeStream(it)
                    }

                if (imageBitmap != null) {
                    val fichierPhoto = java.io.File(
                        context.filesDir,
                        "photo_profil.jpg"
                    )

                    java.io.FileOutputStream(fichierPhoto).use {
                        imageBitmap.compress(
                            android.graphics.Bitmap.CompressFormat.JPEG,
                            90,
                            it
                        )
                    }

                    photoProfil = android.net.Uri.fromFile(fichierPhoto)

                    preferences.edit()
                        .putString("photoProfil", photoProfil.toString())
                        .apply()

                    message = "Photo de profil enregistrée !"
                } else {
                    message = "Impossible de charger cette photo."
                }
            } catch (e: Exception) {
                message = "Erreur lors de l'enregistrement de la photo."
            }
        }
    }

    var ancienNom by remember { mutableStateOf(nomComplet) }
    var ancienTelephone by remember { mutableStateOf(telephone) }
    var ancienEmail by remember { mutableStateOf(email) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(couleurFond)
            .padding(16.dp)
    ) {

        // EN-TÊTE
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Color(0xFF9B4D16),
                    RoundedCornerShape(20.dp)
                )
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Person,
                    contentDescription = "Profil",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )

                Spacer(Modifier.width(10.dp))

                Text(
                    "Mon profil",
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                "Gérez vos informations personnelles",
                fontSize = 14.sp,
                color = Color.White
            )
        }

        Spacer(Modifier.height(20.dp))

        // APPARENCE
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(couleurCarte, RoundedCornerShape(18.dp))
                .padding(18.dp)
        ) {
            Text(
                "Apparence",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF9B4D16)
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (modeSombre) "Mode sombre" else "Mode clair",
                        fontWeight = FontWeight.Bold,
                        color = couleurTexte
                    )

                    Text(
                        "Choisissez l'apparence de l'application",
                        fontSize = 12.sp,
                        color = couleurSecondaire
                    )
                }

                Switch(
                    checked = modeSombre,
                    onCheckedChange = onModeSombreChange
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // PHOTO DE PROFIL
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(couleurCarte, RoundedCornerShape(18.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Ma photo de profil",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = couleurTexte
            )

            Spacer(Modifier.height(16.dp))

            if (photoProfil != null) {
                coil.compose.AsyncImage(
                    model = photoProfil,
                    contentDescription = "Photo de profil",
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(60.dp))
                        .background(Color(0xFFF3E4D8)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(
                            Color(0xFFF3E4D8),
                            RoundedCornerShape(60.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Person,
                        contentDescription = "Photo de profil",
                        tint = Color(0xFF9B4D16),
                        modifier = Modifier.size(55.dp)
                    )
                }
            }

            Spacer(Modifier.height(15.dp))

            Button(
                onClick = {
                    selecteurPhoto.launch("image/*")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF9B4D16)
                )
            ) {
                Icon(
                    Icons.Outlined.CameraAlt,
                    contentDescription = "Choisir une photo"
                )

                Spacer(Modifier.width(8.dp))

                Text("Choisir une photo")
            }

            if (photoProfil != null) {
                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        photoProfil = null

                        preferences.edit()
                            .remove("photoProfil")
                            .apply()

                        java.io.File(
                            context.filesDir,
                            "photo_profil.jpg"
                        ).delete()

                        message = "Photo de profil supprimée !"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFD32F2F)
                    )
                ) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = "Supprimer la photo"
                    )

                    Spacer(Modifier.width(8.dp))

                    Text("Supprimer ma photo")
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // INFORMATIONS PERSONNELLES
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(couleurCarte, RoundedCornerShape(18.dp))
                .padding(16.dp)
        ) {
            Text(
                "Mes informations personnelles",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF9B4D16)
            )

            Spacer(Modifier.height(18.dp))

            if (!modeModification) {
                Button(
                    onClick = {
                        ancienNom = nomComplet
                        ancienTelephone = telephone
                        ancienEmail = email
                        modeModification = true
                        message = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF9B4D16)
                    )
                ) {
                    Text("Modifier mon profil")
                }

                Spacer(Modifier.height(18.dp))
            }

            Text(
                "Nom complet",
                fontWeight = FontWeight.Bold,
                color = couleurSecondaire
            )

            Spacer(Modifier.height(6.dp))

            OutlinedTextField(
                value = nomComplet,
                onValueChange = onNomChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Entrez votre nom complet")
                },
                singleLine = true,
                enabled = modeModification,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = couleurTexte,
                    unfocusedTextColor = couleurTexte,
                    disabledTextColor = couleurTexte,
                    focusedPlaceholderColor = Color.Gray,
                    unfocusedPlaceholderColor = Color.Gray,
                    disabledPlaceholderColor = Color.Gray,
                    focusedContainerColor = couleurChamp,
                    unfocusedContainerColor = couleurChamp,
                    disabledContainerColor = couleurChamp
                )
            )

            Spacer(Modifier.height(15.dp))

            Text(
                "Numéro de téléphone",
                fontWeight = FontWeight.Bold,
                color = couleurSecondaire
            )

            Spacer(Modifier.height(6.dp))

            OutlinedTextField(
                value = telephone,
                onValueChange = onTelephoneChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Entrez votre numéro de téléphone")
                },
                singleLine = true,
                enabled = modeModification,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = couleurTexte,
                    unfocusedTextColor = couleurTexte,
                    disabledTextColor = couleurTexte,
                    focusedPlaceholderColor = Color.Gray,
                    unfocusedPlaceholderColor = Color.Gray,
                    disabledPlaceholderColor = Color.Gray,
                    focusedContainerColor = couleurChamp,
                    unfocusedContainerColor = couleurChamp,
                    disabledContainerColor = couleurChamp
                )
            )

            Spacer(Modifier.height(15.dp))

            Text(
                "Adresse e-mail",
                fontWeight = FontWeight.Bold,
                color = couleurSecondaire
            )

            Spacer(Modifier.height(6.dp))

            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Entrez votre e-mail")
                },
                singleLine = true,
                enabled = modeModification,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = couleurTexte,
                    unfocusedTextColor = couleurTexte,
                    disabledTextColor = couleurTexte,
                    focusedPlaceholderColor = Color.Gray,
                    unfocusedPlaceholderColor = Color.Gray,
                    disabledPlaceholderColor = Color.Gray,
                    focusedContainerColor = couleurChamp,
                    unfocusedContainerColor = couleurChamp,
                    disabledContainerColor = couleurChamp
                )
            )

            if (modeModification) {
                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = {
                        onEnregistrer { succes, messageResultat ->
                            message = if (succes) {
                                modeModification = false
                                messageResultat
                            } else {
                                "Erreur : $messageResultat"
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF9B4D16)
                    )
                ) {
                    Text("Enregistrer les modifications")
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        onNomChange(ancienNom)
                        onTelephoneChange(ancienTelephone)
                        onEmailChange(ancienEmail)

                        modeModification = false
                        message = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Annuler")
                }
            }
        }

        if (message.isNotEmpty()) {
            Spacer(Modifier.height(15.dp))

            Text(
                message,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(couleurCarte, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                color = if (
                    message.contains("Erreur") ||
                    message.contains("Impossible")
                ) {
                    Color(0xFFD32F2F)
                } else {
                    Color(0xFF2E7D32)
                },
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onDeconnexion,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFD32F2F)
            )
        ) {
            Text(
                "Se déconnecter",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "Bienvenue chez Restaurant MK !",
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF9B4D16),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(15.dp))
    }
}
@Composable
fun EcranPanier(
    modeSombre: Boolean,
    panier: List<ArticlePanier>,
    tableClient: String,
    onTableClientChange: (String) -> Unit,
    onSupprimer: (ArticlePanier) -> Unit,
    onChangerQuantite: (ArticlePanier, Int) -> Unit,
    onConfirmer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (modeSombre) Color(0xFF121212) else Color(0xFFF8F6F3))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(15.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (modeSombre) Color(0xFF252525) else Color.White
            ),
            elevation = CardDefaults.cardElevation(3.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.ShoppingCart,
                    contentDescription = "Panier",
                    tint = Color(0xFF9B4D16),
                    modifier = Modifier.size(28.dp)
                )

                Spacer(Modifier.width(10.dp))

                Text(
                    "Mon panier",
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF9B4D16)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            "Retrouvez les repas que vous avez sélectionnés.",
            fontSize = 14.sp,
            color = if (modeSombre) Color.LightGray else Color.Gray
        )

        Spacer(Modifier.height(22.dp))

        if (panier.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (modeSombre) Color(0xFF252525) else Color.White
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(25.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Outlined.ShoppingCart,
                        contentDescription = "Panier vide",
                        tint = Color.Gray,
                        modifier = Modifier.size(40.dp)
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        "Votre panier est vide",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )

                    Text(
                        "Ajoutez vos repas préférés pour commencer.",
                        color = if (modeSombre) Color.LightGray else Color.Gray,
                        fontSize = 13.sp
                    )
                }
            }
        }

        panier.forEach { article ->

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (modeSombre) Color(0xFF252525) else Color.White
                ),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(3.dp)
            ) {
                Column(Modifier.padding(15.dp)) {

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ImageRepas(
                            repas = article.repas,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )

                        Spacer(Modifier.width(12.dp))

                        Text(
                            article.repas.nom,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = if (modeSombre) Color.White else Color(0xFF222222)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Text("Prix unitaire : ${article.repas.prix} $")

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Text("Quantité : ")

                        OutlinedButton(
                            onClick = {
                                if (article.quantite > 1) {
                                    onChangerQuantite(
                                        article,
                                        article.quantite - 1
                                    )
                                }
                            },
                            enabled = article.quantite > 1
                        ) {
                            Icon(
                                Icons.Outlined.Remove,
                                contentDescription = "Diminuer"
                            )
                        }

                        Text(
                            "${article.quantite}",
                            modifier = Modifier.padding(horizontal = 12.dp),
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedButton(
                            onClick = {
                                onChangerQuantite(
                                    article,
                                    article.quantite + 1
                                )
                            }
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Augmenter"
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Total : ${article.repas.prix * article.quantite} $",
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(
                        onClick = { onSupprimer(article) }
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Supprimer",
                            tint = Color.Red
                        )

                        Spacer(Modifier.width(5.dp))

                        Text(
                            "Supprimer",
                            color = Color.Red
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "Votre table",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF9B4D16)
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = tableClient,
            onValueChange = onTableClientChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nom ou numéro de table") },
            placeholder = { Text("Ex. Table 4 ou Table VIP") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = if (modeSombre) Color.White else Color(0xFF222222),
                unfocusedTextColor = if (modeSombre) Color.White else Color(0xFF222222),
                focusedBorderColor = Color(0xFF9B4D16),
                unfocusedBorderColor = if (modeSombre) Color(0xFF777777) else Color(0xFF888888),
                focusedLabelColor = Color(0xFF9B4D16),
                unfocusedLabelColor = if (modeSombre) Color.LightGray else Color.Gray,
                cursorColor = Color(0xFF9B4D16)
            )
        )

        Text(
            "Indiquez votre table pour que le serveur puisse vous apporter votre repas.",
            fontSize = 12.sp,
            color = if (modeSombre) Color.LightGray else Color.Gray
        )

        val total = panier.sumOf {
            it.repas.prix * it.quantite
        }

        Spacer(Modifier.height(8.dp))

        Text(
            "Montant total : $total $",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF9B4D16)
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = onConfirmer,
            enabled = panier.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF9B4D16)
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Confirmer la commande")
        }
    }
}

@Composable
fun MenuBas(
    modeSombre: Boolean,
    ongletActuel: String,
    onOngletChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (modeSombre) Color(0xFF1E1E1E) else Color.White)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {

        val elementsMenu = listOf(
            Triple(Icons.Outlined.Home, "Accueil", "Accueil"),
            Triple(Icons.Outlined.Favorite, "Favoris", "Favoris"),
            Triple(Icons.Outlined.History, "Historique", "Historique"),
            Triple(Icons.Outlined.Person, "Profil", "Profil")
        )

        elementsMenu.forEach { (icone, description, nom) ->

            val selectionne = ongletActuel == nom

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        onOngletChange(nom)
                    }
                    .padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Icon(
                    imageVector = icone,
                    contentDescription = description,
                    modifier = Modifier.size(23.dp),
                    tint = if (selectionne) {
                        Color(0xFF9B4D16)
                    } else {
                        if (modeSombre) Color.LightGray else Color.Gray
                    }
                )

                Text(
                    nom,
                    fontSize = 11.sp,
                    fontWeight = if (selectionne) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Normal
                    },
                    color = if (selectionne) {
                        Color(0xFF9B4D16)
                    } else {
                        if (modeSombre) Color.LightGray else Color.Gray
                    }
                )
            }
        }
    }
}

// ================= ÉCRANS ET COMPOSANTS ADMIN =================

private val CouleurRestaurant = Color(0xFF9B4D16)

@Composable
fun EcranAdmin(
    modeSombre: Boolean,
    onModeSombreChange: (Boolean) -> Unit,
    commandes: List<Commande>,
    plats: List<Repas>,
    onEnregistrerPlat: (Repas, Uri?, (Boolean, String) -> Unit) -> Unit,
    onSupprimerPlat: (Repas) -> Unit,
    onValiderCommande: (Commande) -> Unit,
    onSupprimerCommandes: (List<Commande>) -> Unit
) {
    var commandeSelectionnee by remember { mutableStateOf<Commande?>(null) }
    var commandeASupprimer by remember { mutableStateOf<Commande?>(null) }
    var afficherConfirmationVider by remember { mutableStateOf(false) }
    var platEnEdition by remember { mutableStateOf<Repas?>(null) }
    var afficherFormulairePlat by remember { mutableStateOf(false) }
    var afficherNotifications by remember { mutableStateOf(false) }

    val couleurFond = if (modeSombre) Color(0xFF121212) else Color(0xFFF8F6F3)
    val couleurCarte = if (modeSombre) Color(0xFF252525) else Color.White
    val couleurTexte = if (modeSombre) Color.White else Color(0xFF222222)
    val couleurSecondaire = if (modeSombre) Color(0xFFCCCCCC) else Color.Gray

    val commandesEnAttente = commandes.filter { it.statut == "En attente" }
    val commandesValidees = commandes.filter { it.statut == "Validée" }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(couleurFond)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val largeurEcran = maxWidth
        val largeurContenu = if (largeurEcran > 900.dp) 900.dp else largeurEcran

        Column(
            modifier = Modifier
                .width(largeurContenu)
                .fillMaxHeight()
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {

            // EN-TÊTE ADMINISTRATION
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = CouleurRestaurant
                )
            ) {
                Column(Modifier.padding(20.dp)) {

                    Row(verticalAlignment = Alignment.CenterVertically) {

                        Icon(
                            Icons.Outlined.Restaurant,
                            "Restaurant",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )

                        Spacer(Modifier.width(10.dp))

                        Text(
                            "Administration",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )

                        // BOUTON MODE CLAIR / SOMBRE
                        Switch(
                            checked = modeSombre,
                            onCheckedChange = { nouveauMode ->
                                onModeSombreChange(nouveauMode)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF5D321D),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color.Gray
                            )
                        )

                        Spacer(Modifier.width(4.dp))

                        // NOTIFICATIONS
                        Box {
                            IconButton(
                                onClick = { afficherNotifications = true }
                            ) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = "Notifications des commandes",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            if (commandesEnAttente.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(19.dp)
                                        .background(
                                            Color(0xFFD32F2F),
                                            RoundedCornerShape(50)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        if (commandesEnAttente.size > 9) "9+"
                                        else commandesEnAttente.size.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        "Bienvenue dans votre espace de gestion.",
                        color = Color.White,
                        fontSize = 14.sp
                    )

                    Text(
                        if (modeSombre) "Mode sombre activé" else "Mode clair activé",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // STATISTIQUES
            if (largeurEcran < 380.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

                    CarteStatistiqueAdmin(
                        "Total",
                        commandes.size,
                        Modifier.fillMaxWidth(),
                        modeSombre
                    )

                    CarteStatistiqueAdmin(
                        "En attente",
                        commandesEnAttente.size,
                        Modifier.fillMaxWidth(),
                        modeSombre
                    )

                    CarteStatistiqueAdmin(
                        "Validées",
                        commandesValidees.size,
                        Modifier.fillMaxWidth(),
                        modeSombre
                    )
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    CarteStatistiqueAdmin(
                        "Total",
                        commandes.size,
                        Modifier.weight(1f),
                        modeSombre
                    )

                    CarteStatistiqueAdmin(
                        "En attente",
                        commandesEnAttente.size,
                        Modifier.weight(1f),
                        modeSombre
                    )

                    CarteStatistiqueAdmin(
                        "Validées",
                        commandesValidees.size,
                        Modifier.weight(1f),
                        modeSombre
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // GESTION DES PLATS
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Gestion des plats",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = couleurTexte,
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = {
                        platEnEdition = null
                        afficherFormulairePlat = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CouleurRestaurant
                    )
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("Ajouter")
                }
            }

            Spacer(Modifier.height(12.dp))

            if (plats.isEmpty()) {
                MessageVideAdmin(
                    "Aucun plat enregistré dans Firestore. Ajoutez votre premier plat.",
                    modeSombre
                )
            } else {
                plats.forEach { plat ->
                    CartePlatAdmin(
                        plat = plat,
                        modeSombre = modeSombre,
                        onModifier = {
                            platEnEdition = plat
                            afficherFormulairePlat = true
                        },
                        onSupprimer = {
                            onSupprimerPlat(plat)
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }

            Spacer(Modifier.height(28.dp))

            // COMMANDES EN ATTENTE
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Schedule,
                    contentDescription = "En attente",
                    tint = CouleurRestaurant
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Commandes en attente",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = couleurTexte
                )
            }

            Spacer(Modifier.height(12.dp))

            if (commandesEnAttente.isEmpty()) {
                MessageVideAdmin("Aucune commande en attente.", modeSombre)
            } else {
                commandesEnAttente.forEach { commande ->
                    CarteCommandeAdmin(
                        commande,
                        modeSombre,
                        onVoirDetails = {
                            commandeSelectionnee = commande
                        },
                        onValider = {
                            onValiderCommande(commande)
                        },
                        onSupprimer = {
                            commandeASupprimer = commande
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }

            Spacer(Modifier.height(25.dp))

            // HISTORIQUE DES COMMANDES
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Historique des commandes",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = couleurTexte,
                    modifier = Modifier.weight(1f)
                )

                TextButton(
                    onClick = { afficherConfirmationVider = true },
                    enabled = commandes.isNotEmpty()
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = Color(0xFFD32F2F))
                    Spacer(Modifier.width(5.dp))
                    Text("Vider", color = Color(0xFFD32F2F))
                }
            }

            Spacer(Modifier.height(8.dp))

            // COMMANDES VALIDÉES
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = "Commandes validées",
                    tint = Color(0xFF2E7D32)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Commandes validées",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = couleurTexte
                )
            }

            Spacer(Modifier.height(12.dp))

            if (commandesValidees.isEmpty()) {
                MessageVideAdmin(
                    "Aucune commande validée pour le moment.",
                    modeSombre
                )
            } else {
                commandesValidees.forEach { commande ->
                    CarteCommandeAdmin(
                        commande,
                        modeSombre,
                        onVoirDetails = {
                            commandeSelectionnee = commande
                        },
                        onValider = {},
                        onSupprimer = {
                            commandeASupprimer = commande
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }

    // NOTIFICATIONS
    if (afficherNotifications) {
        AlertDialog(
            onDismissRequest = { afficherNotifications = false },
            containerColor = couleurCarte,
            title = {
                Text(
                    "Nouvelles commandes",
                    fontWeight = FontWeight.Bold,
                    color = couleurTexte
                )
            },
            text = {
                if (commandesEnAttente.isEmpty()) {
                    Text(
                        "Aucune nouvelle commande en attente.",
                        color = couleurTexte
                    )
                } else {
                    Column(
                        Modifier
                            .heightIn(max = 480.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        commandesEnAttente.forEach { commande ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (modeSombre)
                                        Color(0xFF353535)
                                    else
                                        Color(0xFFFFF4E8)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        "Nouvelle commande #${commande.id.takeLast(6)}",
                                        fontWeight = FontWeight.Bold,
                                        color = CouleurRestaurant
                                    )

                                    Spacer(Modifier.height(6.dp))

                                    Text(
                                        "TABLE : ${commande.tableClient.ifBlank { "Non renseignée" }}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = Color(0xFFD32F2F)
                                    )

                                    Spacer(Modifier.height(4.dp))

                                    Text(
                                        "Client : ${commande.nomClient.ifBlank { "Non renseigné" }}",
                                        color = couleurTexte
                                    )

                                    if (commande.telephoneClient.isNotBlank()) {
                                        Text(
                                            "Téléphone : ${commande.telephoneClient}",
                                            color = couleurTexte
                                        )
                                    }

                                    Spacer(Modifier.height(6.dp))

                                    Text(
                                        "Repas :",
                                        fontWeight = FontWeight.SemiBold,
                                        color = couleurTexte
                                    )

                                    commande.articles.forEach { article ->
                                        Text(
                                            "• ${article.repas.nom} x${article.quantite}",
                                            color = couleurTexte
                                        )
                                    }

                                    Spacer(Modifier.height(6.dp))

                                    Text(
                                        "Total : ${commande.montantTotal} $",
                                        fontWeight = FontWeight.Bold,
                                        color = couleurTexte
                                    )

                                    TextButton(
                                        onClick = {
                                            afficherNotifications = false
                                            commandeSelectionnee = commande
                                        }
                                    ) {
                                        Text("Voir les détails")
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { afficherNotifications = false }
                ) {
                    Text("Fermer")
                }
            }
        )
    }

    // FORMULAIRE D'AJOUT OU DE MODIFICATION
    if (afficherFormulairePlat) {
        FormulairePlatAdmin(
            platInitial = platEnEdition,
            onFermer = {
                afficherFormulairePlat = false
            },
            onEnregistrer = { plat, imageUri, terminer ->
                onEnregistrerPlat(plat, imageUri) { succes, message ->
                    terminer(succes, message)
                    if (succes) afficherFormulairePlat = false
                }
            }
        )
    }

    // DÉTAILS D'UNE COMMANDE
    commandeSelectionnee?.let { commande ->
        AlertDialog(
            onDismissRequest = {
                commandeSelectionnee = null
            },
            containerColor = couleurCarte,
            title = {
                Text(
                    "Détails de la commande",
                    fontWeight = FontWeight.Bold,
                    color = couleurTexte
                )
            },
            text = {
                Column(
                    Modifier
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Date : ${commande.date}", color = couleurTexte)

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Table : ${commande.tableClient.ifBlank { "Non renseignée" }}",
                        fontWeight = FontWeight.Bold,
                        color = CouleurRestaurant
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Statut : ${commande.statut}",
                        color = couleurTexte
                    )

                    Spacer(Modifier.height(15.dp))

                    Text(
                        "Repas commandés",
                        fontWeight = FontWeight.Bold,
                        color = CouleurRestaurant
                    )

                    Spacer(Modifier.height(8.dp))

                    commande.articles.forEach { article ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${article.repas.nom} x${article.quantite}",
                                modifier = Modifier.weight(1f),
                                color = couleurTexte
                            )

                            Text(
                                "${article.repas.prix * article.quantite} $",
                                fontWeight = FontWeight.Bold,
                                color = couleurTexte
                            )
                        }
                    }

                    Spacer(Modifier.height(15.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(10.dp))

                    Text(
                        "Montant total : ${commande.montantTotal} $",
                        fontWeight = FontWeight.Bold,
                        color = CouleurRestaurant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { commandeSelectionnee = null }
                ) {
                    Text("Fermer")
                }
            }
        )
    }

    // CONFIRMATION DE SUPPRESSION D'UNE COMMANDE
    commandeASupprimer?.let { commande ->
        AlertDialog(
            onDismissRequest = { commandeASupprimer = null },
            title = { Text("Supprimer cette commande ?") },
            text = {
                Text(
                    "Cette suppression sera définitive. La commande disparaîtra également de l'historique du client."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSupprimerCommandes(listOf(commande))
                        commandeASupprimer = null
                    }
                ) {
                    Text("Supprimer", color = Color(0xFFD32F2F))
                }
            },
            dismissButton = {
                TextButton(onClick = { commandeASupprimer = null }) {
                    Text("Annuler")
                }
            }
        )
    }

    // CONFIRMATION POUR VIDER TOUT L'HISTORIQUE
    if (afficherConfirmationVider) {
        AlertDialog(
            onDismissRequest = { afficherConfirmationVider = false },
            title = { Text("Vider tout l'historique ?") },
            text = {
                Text(
                    "Vous allez supprimer définitivement ${commandes.size} commande(s) de Firestore. Elles ne seront plus visibles non plus chez les clients. Cette action est irréversible."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSupprimerCommandes(commandes)
                        afficherConfirmationVider = false
                    }
                ) {
                    Text("Tout supprimer", color = Color(0xFFD32F2F))
                }
            },
            dismissButton = {
                TextButton(onClick = { afficherConfirmationVider = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

// FORMULAIRE DES PLATS
@Composable
private fun FormulairePlatAdmin(
    platInitial: Repas?,
    onFermer: () -> Unit,
    onEnregistrer: (Repas, Uri?, (Boolean, String) -> Unit) -> Unit
) {
    var nom by remember(platInitial?.id) {
        mutableStateOf(platInitial?.nom ?: "")
    }

    var categorie by remember(platInitial?.id) {
        mutableStateOf(platInitial?.categorie ?: "Plats")
    }

    var prix by remember(platInitial?.id) {
        mutableStateOf(platInitial?.prix?.toString() ?: "")
    }

    var description by remember(platInitial?.id) {
        mutableStateOf(platInitial?.description ?: "")
    }

    var imageUri by remember(platInitial?.id) {
        mutableStateOf<Uri?>(null)
    }

    var enregistrement by remember {
        mutableStateOf(false)
    }

    var messageErreur by remember {
        mutableStateOf("")
    }

    val selecteurImage = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        imageUri = uri
    }

    AlertDialog(
        onDismissRequest = {
            if (!enregistrement) onFermer()
        },
        title = {
            Text(
                if (platInitial == null) "Ajouter un plat"
                else "Modifier le plat",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    nom,
                    { nom = it },
                    label = { Text("Nom du plat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    categorie,
                    { categorie = it },
                    label = {
                        Text("Catégorie (Plats, Boissons, Desserts…)")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    prix,
                    { prix = it.filter(Char::isDigit) },
                    label = { Text("Prix en dollars") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    description,
                    { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )

                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        selecteurImage.launch("image/*")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !enregistrement
                ) {
                    Icon(
                        Icons.Outlined.Image,
                        contentDescription = null
                    )

                    Spacer(Modifier.width(8.dp))

                    Text(
                        if (imageUri != null) "Image sélectionnée"
                        else if (
                            platInitial?.imageUrl?.isNotBlank() == true ||
                            platInitial?.imageKey?.isNotBlank() == true
                        ) "Changer l'image"
                        else "Choisir une image"
                    )
                }

                if (
                    imageUri == null &&
                    platInitial?.imageUrl.isNullOrBlank() &&
                    platInitial?.imageKey.isNullOrBlank()
                ) {
                    Text(
                        "Une image est obligatoire.",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                }

                if (messageErreur.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        messageErreur,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp
                    )
                }

                if (enregistrement) {
                    Spacer(Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )

                        Spacer(Modifier.width(10.dp))

                        Text("Enregistrement du plat…")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !enregistrement,
                onClick = {
                    val prixNombre = prix.toIntOrNull()

                    if (
                        nom.isBlank() ||
                        categorie.isBlank() ||
                        prixNombre == null ||
                        prixNombre <= 0
                    ) {
                        messageErreur =
                            "Complétez le nom, la catégorie et un prix valide."
                    } else {
                        enregistrement = true
                        messageErreur = ""

                        val plat = Repas(
                            nom = nom.trim(),
                            categorie = categorie.trim(),
                            prix = prixNombre,
                            description = description.trim(),
                            image = platInitial?.image ?: 0,
                            imageUrl = platInitial?.imageUrl ?: "",
                            id = platInitial?.id ?: "",
                            imageKey = platInitial?.imageKey ?: ""
                        )

                        onEnregistrer(plat, imageUri) { succes, message ->
                            enregistrement = false

                            if (!succes) {
                                messageErreur = message
                            } else {
                                onFermer()
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CouleurRestaurant
                )
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onFermer,
                enabled = !enregistrement
            ) {
                Text("Annuler")
            }
        }
    )
}

// CARTE D'UN PLAT
@Composable
private fun CartePlatAdmin(
    plat: Repas,
    modeSombre: Boolean,
    onModifier: () -> Unit,
    onSupprimer: () -> Unit
) {
    val couleurCarte = if (modeSombre) Color(0xFF252525) else Color.White
    val couleurTexte = if (modeSombre) Color.White else Color(0xFF222222)
    val couleurSecondaire = if (modeSombre) Color(0xFFCCCCCC) else Color.Gray

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = couleurCarte
        )
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ImageRepas(
                    repas = plat,
                    modifier = Modifier.size(76.dp)
                )

                Spacer(Modifier.width(12.dp))

                Column(Modifier.weight(1f)) {
                    Text(
                        plat.nom,
                        fontWeight = FontWeight.Bold,
                        color = couleurTexte
                    )

                    Text(
                        "${plat.categorie} • ${plat.prix} $",
                        color = couleurSecondaire,
                        fontSize = 13.sp
                    )

                    if (plat.description.isNotBlank()) {
                        Text(
                            plat.description,
                            color = couleurSecondaire,
                            fontSize = 12.sp,
                            maxLines = 2
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onModifier,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("Modifier")
                }

                OutlinedButton(
                    onClick = onSupprimer,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFB3261E)
                    )
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("Supprimer")
                }
            }
        }
    }
}

// CARTE STATISTIQUE
@Composable
fun CarteStatistiqueAdmin(
    titre: String,
    nombre: Int,
    modifier: Modifier = Modifier,
    modeSombre: Boolean = false
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (modeSombre)
                Color(0xFF252525)
            else
                Color.White
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "$nombre",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = CouleurRestaurant
            )

            Text(
                titre,
                fontSize = 11.sp,
                color = if (modeSombre)
                    Color(0xFFCCCCCC)
                else
                    Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

// CARTE D'UNE COMMANDE
@Composable
fun CarteCommandeAdmin(
    commande: Commande,
    modeSombre: Boolean,
    onVoirDetails: () -> Unit,
    onValider: () -> Unit,
    onSupprimer: () -> Unit
) {
    val couleurCarte = if (modeSombre) Color(0xFF252525) else Color.White
    val couleurTexte = if (modeSombre) Color.White else Color(0xFF222222)
    val couleurSecondaire = if (modeSombre) Color(0xFFCCCCCC) else Color.Gray

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = couleurCarte
        ),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(Modifier.padding(15.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Receipt,
                        contentDescription = "Commande",
                        tint = CouleurRestaurant
                    )

                    Spacer(Modifier.width(8.dp))

                    Text(
                        "Commande",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = couleurTexte
                    )
                }

                Text(
                    commande.statut,
                    color = if (commande.statut == "Validée")
                        Color(0xFF2E7D32)
                    else
                        Color(0xFFFF9800),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                "Date : ${commande.date}",
                color = couleurSecondaire,
                fontSize = 13.sp
            )

            Text(
                "${commande.articles.sumOf { it.quantite }} article(s)",
                color = couleurSecondaire,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "Total : ${commande.montantTotal} $",
                fontWeight = FontWeight.Bold,
                color = CouleurRestaurant,
                fontSize = 18.sp
            )

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onVoirDetails,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Outlined.Visibility,
                    contentDescription = "Voir les détails"
                )

                Spacer(Modifier.width(8.dp))

                Text("Voir les détails")
            }

            if (commande.statut == "En attente") {
                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = onValider,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2E7D32)
                    )
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = "Valider"
                    )

                    Spacer(Modifier.width(8.dp))

                    Text("Valider la commande")
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                onClick = onSupprimer,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFFD32F2F)
                )
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = "Supprimer")
                Spacer(Modifier.width(8.dp))
                Text("Supprimer la commande")
            }
        }
    }
}

// MESSAGE VIDE
@Composable
fun MessageVideAdmin(
    message: String,
    modeSombre: Boolean = false
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (modeSombre)
                Color(0xFF252525)
            else
                Color.White
        )
    ) {
        Text(
            message,
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            color = if (modeSombre)
                Color(0xFFCCCCCC)
            else
                Color.Gray,
            textAlign = TextAlign.Center
        )
    }
}
