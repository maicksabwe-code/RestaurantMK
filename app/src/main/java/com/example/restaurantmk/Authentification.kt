package com.example.restaurantmk
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

// Créer un compte dans Firebase Authentication.
fun creerCompte(
    email: String,
    motDePasse: String,
    onResultat: (Boolean, String) -> Unit
) {
    FirebaseAuth.getInstance()
        .createUserWithEmailAndPassword(email.trim(), motDePasse)
        .addOnCompleteListener { resultat ->

            if (resultat.isSuccessful) {
                onResultat(true, "Compte créé avec succès !")
            } else {
                onResultat(
                    false,
                    resultat.exception?.localizedMessage
                        ?: "Une erreur est survenue."
                )
            }
        }
}

// Connecter un utilisateur.
fun connecterCompte(
    email: String,
    motDePasse: String,
    onResultat: (Boolean, String) -> Unit
) {
    FirebaseAuth.getInstance()
        .signInWithEmailAndPassword(email.trim(), motDePasse)
        .addOnCompleteListener { resultat ->

            if (resultat.isSuccessful) {
                onResultat(true, "Connexion réussie !")

            } else {
                val erreur = resultat.exception
                val codeErreur =
                    (erreur as? com.google.firebase.auth.FirebaseAuthException)?.errorCode

                val message = when (codeErreur) {
                    "ERROR_INVALID_EMAIL" ->
                        "L'adresse e-mail est invalide."

                    "ERROR_WRONG_PASSWORD",
                    "ERROR_INVALID_CREDENTIAL",
                    "ERROR_INVALID_LOGIN_CREDENTIALS" ->
                        "Adresse e-mail ou mot de passe incorrect."

                    "ERROR_USER_NOT_FOUND" ->
                        "Aucun compte ne correspond à cette adresse e-mail."

                    "ERROR_USER_DISABLED" ->
                        "Ce compte a été désactivé."

                    "ERROR_TOO_MANY_REQUESTS" ->
                        "Trop de tentatives. Veuillez réessayer plus tard."

                    "ERROR_NETWORK_REQUEST_FAILED" ->
                        "Problème de connexion Internet. Vérifiez votre réseau."

                    else ->
                        "Impossible de se connecter. Veuillez réessayer."
                }

                onResultat(false, message)
            }
        }
}

// Déconnecter l'utilisateur.
fun deconnecterCompte() {
    FirebaseAuth.getInstance().signOut()
}

// Enregistrer le profil de l'utilisateur dans Firestore.
fun enregistrerProfilCloud(
    nomComplet: String,
    telephone: String,
    email: String,
    onResultat: (Boolean, String) -> Unit
) {
    val utilisateur = FirebaseAuth.getInstance().currentUser

    if (utilisateur == null) {
        onResultat(false, "Utilisateur non connecté.")
        return
    }

    val profil = hashMapOf(
        "uid" to utilisateur.uid,
        "nomComplet" to nomComplet,
        "telephone" to telephone,
        "email" to email.trim(),

        // Tout nouvel inscrit devient automatiquement client.
        "role" to "client",

        "dateCreation" to FieldValue.serverTimestamp()
    )

    FirebaseFirestore.getInstance()
        .collection("users")
        .document(utilisateur.uid)
        .set(profil)
        .addOnSuccessListener {
            onResultat(true, "Profil enregistré avec succès.")
        }
        .addOnFailureListener { erreur ->
            onResultat(
                false,
                erreur.localizedMessage ?: "Erreur d'enregistrement."
            )
        }
}
